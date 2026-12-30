package com.m2redx.whtandroid.data.repository

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Base64
import android.util.Log
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.room.withTransaction
import com.m2redx.whtandroid.data.backup.BackupContent
import com.m2redx.whtandroid.data.backup.BackupSettings
import com.m2redx.whtandroid.data.backup.BackupTables
import com.m2redx.whtandroid.data.backup.readBackup
import com.m2redx.whtandroid.data.backup.writeTo
import com.m2redx.whtandroid.data.local.WhtDatabase
import com.m2redx.whtandroid.data.profile.DataStoreProfileRepository
import com.m2redx.whtandroid.domain.repository.BackupRepository
import com.m2redx.whtandroid.domain.repository.BackupSummary
import com.m2redx.whtandroid.domain.repository.NotABackupException
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class FileBackupRepository @Inject constructor(
    private val database: WhtDatabase,
    private val dataStore: DataStore<Preferences>,
    @param:ApplicationContext private val context: Context,
    private val clock: Clock,
) : BackupRepository {

    private val photoDirectory get() = DataStoreProfileRepository.ownPhotoDirectory(context)

    // Leaving the screen must not leave half a file or half a restore behind.
    override suspend fun save(uri: String) = withContext(NonCancellable + Dispatchers.IO) {
        val content = readEverything()
        try {
            val output = access { context.contentResolver.openOutputStream(uri.toUri(), "wt") }
            output.use { content.writeTo(it) }
        } catch (e: IOException) {
            deleteUnfinished(uri.toUri())
            throw e
        }
    }

    override suspend fun inspect(uri: String): BackupSummary = withContext(Dispatchers.IO) { read(uri).summary() }

    override suspend fun restore(uri: String) = withContext(NonCancellable + Dispatchers.IO) {
        val content = read(uri)
        val photo = content.ownPhoto?.let { savePhoto(decodePhoto(it)) }
        try {
            // A failure in the settings also takes back the tables.
            database.withTransaction {
                replaceTables(content.tables)
                dataStore.edit {
                    content.settings.writeTo(it)
                    if (photo == null) {
                        it.remove(DataStoreProfileRepository.OWN_PHOTO)
                    } else {
                        it[DataStoreProfileRepository.OWN_PHOTO] = photo.name
                    }
                }
            }
        } catch (e: Exception) {
            photo?.delete()
            throw e
        }
        photoDirectory.listFiles().orEmpty().filter { it != photo }.forEach {
            if (!it.delete()) Log.w(TAG, "Could not delete the previous photo")
        }
    }

    private suspend fun readEverything(): BackupContent {
        val preferences = dataStore.data.first()
        val dao = database.backupDao()
        val tables = database.withTransaction {
            BackupTables(
                events = dao.events(),
                completions = dao.completions(),
                shoppingItems = dao.shoppingItems(),
                shoppingProducts = dao.shoppingProducts(),
                exercises = dao.exercises(),
                sets = dao.sets(),
                foods = dao.foods(),
                pets = dao.pets(),
                weights = dao.weights(),
                periods = dao.periods(),
                water = dao.water(),
                medicines = dao.medicines(),
                templates = dao.templates(),
                templateExercises = dao.templateExercises(),
            )
        }
        val photo = preferences[DataStoreProfileRepository.OWN_PHOTO]?.let { File(photoDirectory, it) }
        return BackupContent(
            createdAt = clock.millis(),
            tables = tables,
            settings = BackupSettings.from(preferences),
            ownPhoto = photo?.takeIf { it.exists() }?.let { Base64.encodeToString(it.readBytes(), Base64.NO_WRAP) },
        )
    }

    private suspend fun replaceTables(tables: BackupTables) = with(database.backupDao()) {
        // What refers to another table goes first, and comes back last.
        deleteSets()
        deleteExercises()
        deleteShoppingItems()
        deleteCompletions()
        deleteEvents()
        deleteShoppingProducts()
        deleteFoods()
        deletePets()
        deleteWeights()
        deletePeriods()
        deleteWater()
        deleteMedicines()
        deleteTemplateExercises()
        deleteTemplates()

        insertEvents(tables.events)
        insertCompletions(tables.completions)
        insertShoppingItems(tables.shoppingItems)
        insertShoppingProducts(tables.shoppingProducts)
        insertExercises(tables.exercises)
        insertSets(tables.sets)
        insertFoods(tables.foods)
        insertPets(tables.pets)
        insertWeights(tables.weights)
        insertPeriods(tables.periods)
        insertWater(tables.water)
        insertMedicines(tables.medicines)
        insertTemplates(tables.templates)
        insertTemplateExercises(tables.templateExercises)
    }

    private fun read(uri: String): BackupContent =
        access { context.contentResolver.openInputStream(uri.toUri()) }.use(::readBackup)

    private fun <T : Any> access(open: () -> T?): T = try {
        open() ?: throw IOException("The file is gone")
    } catch (e: SecurityException) {
        throw IOException("The file may not be used any more", e)
    }

    /** Nobody should later mistake it for a backup. */
    private fun deleteUnfinished(uri: Uri) {
        try {
            DocumentsContract.deleteDocument(context.contentResolver, uri)
        } catch (e: Exception) {
            // Whatever a place for files throws here, the reason that saving failed is what matters.
            Log.w(TAG, "Could not delete an unfinished backup", e)
        }
    }

    private fun decodePhoto(photo: String): ByteArray = try {
        Base64.decode(photo, Base64.NO_WRAP)
    } catch (e: IllegalArgumentException) {
        throw NotABackupException(e)
    }

    private fun savePhoto(bytes: ByteArray): File {
        photoDirectory.mkdirs()
        // A new name each time, so that a new photo is noticed.
        return File(photoDirectory, UUID.randomUUID().toString()).apply { writeBytes(bytes) }
    }

    private fun BackupContent.summary() = BackupSummary(
        createdAt = Instant.ofEpochMilli(createdAt),
        events = tables.events.size,
        workoutSets = tables.sets.size,
        foods = tables.foods.size,
        weights = tables.weights.size,
        pets = tables.pets.size,
        periods = tables.periods.size,
    )

    private companion object {
        const val TAG = "BackupRepository"
    }
}
