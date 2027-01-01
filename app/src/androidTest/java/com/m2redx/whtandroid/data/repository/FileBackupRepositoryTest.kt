package com.m2redx.whtandroid.data.repository

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.m2redx.whtandroid.core.account.GoogleSignIn
import com.m2redx.whtandroid.core.account.SignInResult
import com.m2redx.whtandroid.data.local.EventCompletionEntity
import com.m2redx.whtandroid.data.local.EventEntity
import com.m2redx.whtandroid.data.local.FoodEntryEntity
import com.m2redx.whtandroid.data.local.MedicineEntity
import com.m2redx.whtandroid.data.local.PeriodEntity
import com.m2redx.whtandroid.data.local.PetEntity
import com.m2redx.whtandroid.data.local.ShoppingItemEntity
import com.m2redx.whtandroid.data.local.ShoppingProductEntity
import com.m2redx.whtandroid.data.local.WaterEntity
import com.m2redx.whtandroid.data.local.WeightEntity
import com.m2redx.whtandroid.data.local.WhtDatabase
import com.m2redx.whtandroid.data.local.WorkoutExerciseEntity
import com.m2redx.whtandroid.data.local.WorkoutSetEntity
import com.m2redx.whtandroid.data.local.WorkoutTemplateEntity
import com.m2redx.whtandroid.data.local.WorkoutTemplateExerciseEntity
import com.m2redx.whtandroid.data.shared.FirebaseConnection
import com.m2redx.whtandroid.data.shared.FirestoreSharedListRepository
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.domain.model.PetKind
import com.m2redx.whtandroid.domain.repository.BackupSummary
import com.m2redx.whtandroid.domain.repository.NotABackupException
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

/** Works in a folder of its own, so what is already on the device is left alone. */
class FileBackupRepositoryTest {

    private val now = Instant.parse("2026-12-25T12:00:00Z")
    private val folder = File(
        ApplicationProvider.getApplicationContext<Context>().cacheDir,
        "backup-test-${UUID.randomUUID()}",
    ).apply { mkdirs() }
    private val scope = CoroutineScope(Dispatchers.IO)
    private val old = Phone("old")
    private val new = Phone("new")
    private val file = File(folder, "test.whtbackup")
    private val uri = Uri.fromFile(file).toString()

    @After
    fun tearDown() {
        old.database.close()
        new.database.close()
        scope.cancel()
        folder.deleteRecursively()
    }

    @Test
    fun everythingMovesToAnotherPhone() = runBlocking {
        old.fill("a", photo = byteArrayOf(1, 2, 3))
        new.fill("b", photo = byteArrayOf(9))

        old.repository.save(uri)
        assertEquals(BackupSummary(now, 1, 1, 1, 1, 1, 1), new.repository.inspect(uri))
        assertEquals(listOf("b"), new.titles())

        new.repository.restore(uri)

        assertEquals(old.rows(), new.rows())
        assertEquals("a", new.dataStore.data.first()[Theme])
        assertArrayEquals(byteArrayOf(1, 2, 3), new.photos.listFiles()!!.single().readBytes())
        assertEquals(new.photos.list()!!.single(), new.dataStore.data.first()[Photo])
    }

    @Test
    fun aPhotoThatIsNotInTheBackupIsRemoved() = runBlocking {
        old.fill("a", photo = null)
        new.fill("b", photo = byteArrayOf(9))
        old.repository.save(uri)

        new.repository.restore(uri)

        assertEquals(null, new.dataStore.data.first()[Photo])
        assertEquals(emptyList<String>(), new.photos.list().orEmpty().toList())
    }

    @Test
    fun aDamagedFileChangesNothing() = runBlocking {
        old.fill("a", photo = null)
        new.fill("b", photo = byteArrayOf(9))
        old.repository.save(uri)
        file.writeBytes(file.readBytes().dropLast(30).toByteArray())
        val before = new.rows()

        assertThrows(NotABackupException::class.java) { runBlocking { new.repository.restore(uri) } }

        assertEquals(before, new.rows())
        assertEquals("b", new.dataStore.data.first()[Theme])
        assertEquals(1, new.photos.list()!!.size)
    }

    @Test
    fun aFailureHalfwayTakesBackWhatWasReplaced() = runBlocking {
        old.fill("a", photo = byteArrayOf(1))
        new.fill("b", photo = byteArrayOf(9))
        old.repository.save(uri)
        val before = new.rows()
        val failing = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = new.dataStore.data

            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                throw IOException("Full")
        }
        val repository = FileBackupRepository(new.database, failing, new.context, Clock.systemUTC())

        assertThrows(IOException::class.java) { runBlocking { repository.restore(uri) } }

        assertEquals(before, new.rows())
        assertArrayEquals(byteArrayOf(9), new.photos.listFiles()!!.single().readBytes())
    }

    @Test
    fun aPlaceThatCannotBeWrittenIsReported() {
        val nowhere = Uri.fromFile(File(folder, "missing/test.whtbackup")).toString()

        assertThrows(IOException::class.java) { runBlocking { old.repository.save(nowhere) } }
        assertThrows(IOException::class.java) { runBlocking { old.repository.inspect(nowhere) } }
        assertFalse(File(folder, "missing").exists())
    }

    /** A new table has to be added to the backups as well. */
    @Test
    fun noTableIsForgotten() = runBlocking {
        old.fill("a", photo = null)

        val tables = old.tableNames()

        assertEquals(tables.size, old.rows().size)
        tables.forEach { assertEquals(it, 1, old.count(it)) }
        old.repository.save(uri)
        new.repository.restore(uri)
        tables.forEach { assertEquals(it, 1, new.count(it)) }
    }

    @Test
    fun erasingLeavesNothingButTheBackup() = runBlocking {
        old.fill("a", photo = byteArrayOf(1))
        old.dataStore.edit { it[stringPreferencesKey("profile_email")] = "ada@example.com" }
        val accountPhoto = File(old.photos.parentFile, "profile/photo").apply {
            parentFile!!.mkdirs()
            writeBytes(byteArrayOf(2))
        }
        old.repository.save(uri)
        val saved = file.readBytes()
        val signIn = FakeSignIn()
        val sharedLists = FirestoreSharedListRepository(FirebaseConnection(old.context), old.dataStore, Clock.systemUTC())

        val eraser = LocalDataEraser(old.database, old.dataStore, signIn, sharedLists, old.context)
        eraser.eraseEverything()
        // There is no account any more, and nothing to delete is no problem.
        eraser.eraseEverything()

        old.tableNames().forEach { assertEquals(it, 0, old.count(it)) }
        assertEquals(emptyMap<Preferences.Key<*>, Any>(), old.dataStore.data.first().asMap())
        assertFalse(old.photos.exists())
        assertFalse(accountPhoto.exists())
        assertEquals(1, signIn.forgotten)
        assertArrayEquals(saved, file.readBytes())
    }

    private class FakeSignIn : GoogleSignIn {
        var forgotten = 0
        override val isAvailable = true

        override suspend fun chooseAccount(activity: Activity): SignInResult = SignInResult.Cancelled

        override suspend fun forgetAccount() {
            forgotten++
        }
    }

    private inner class Phone(name: String) {
        private val files = File(folder, name).apply { mkdirs() }
        val context = object : ContextWrapper(ApplicationProvider.getApplicationContext()) {
            override fun getFilesDir(): File = files
        }
        val photos = File(files, "own-photo")
        val database = Room.inMemoryDatabaseBuilder(context, WhtDatabase::class.java).build()
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) { File(files, "test.preferences_pb") }
        val repository = FileBackupRepository(database, dataStore, context, Clock.fixed(now, ZoneOffset.UTC))

        suspend fun fill(id: String, photo: ByteArray?) {
            with(database.backupDao()) {
                insertEvents(
                    listOf(
                        EventEntity(
                            id, id, "Not", EventType.ROUTINE, 5, 6, false, "Europe/Istanbul", "FREQ=DAILY", 15,
                            false, 1, 2, EventCategory.WORKOUT, petId = "p$id", ringsAsAlarm = true, medicineId = "m$id",
                        ),
                    ),
                )
                insertCompletions(listOf(EventCompletionEntity(id, 20_811)))
                insertShoppingItems(listOf(ShoppingItemEntity("i$id", id, 20_811, "Süt", "2", true, 3)))
                insertShoppingProducts(listOf(ShoppingProductEntity("sut", "Süt $id", 4, 5)))
                insertExercises(listOf(WorkoutExerciseEntity(7, id, 20_811, "Bench", "bench", ExerciseKind.STRENGTH)))
                insertSets(listOf(WorkoutSetEntity(9, 7, 10, 100_000, null, null)))
                insertFoods(listOf(FoodEntryEntity(3, 20_811, Meal.BREAKFAST, "Simit $id", "simit", null, 280, 2)))
                insertPets(listOf(PetEntity("p$id", "Boncuk", PetKind.CAT, 6)))
                insertWeights(listOf(WeightEntity(20_811, 71.5)))
                insertPeriods(listOf(PeriodEntity(20_800, null)))
                insertWater(listOf(WaterEntity(20_811, 6)))
                insertMedicines(listOf(MedicineEntity("m$id", "D vitamini", 1, 30, 7)))
                insertTemplates(listOf(WorkoutTemplateEntity(4, "Göğüs $id")))
                insertTemplateExercises(listOf(WorkoutTemplateExerciseEntity(5, 4, "Bench", ExerciseKind.STRENGTH, 3)))
            }
            dataStore.edit {
                it[Theme] = id
                if (photo != null) {
                    photos.mkdirs()
                    File(photos, "photo-$id").writeBytes(photo)
                    it[Photo] = "photo-$id"
                }
            }
        }

        suspend fun rows(): List<List<Any>> = with(database.backupDao()) {
            listOf(
                events(), completions(), shoppingItems(), shoppingProducts(), exercises(),
                sets(), foods(), pets(), weights(), periods(), water(), medicines(),
                templates(), templateExercises(),
            )
        }

        suspend fun titles() = database.backupDao().events().map { it.title }

        fun tableNames(): List<String> = query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' " +
                "AND name NOT LIKE 'android_%' AND name NOT LIKE 'room_%'",
        )

        fun count(table: String): Int = query("SELECT count(*) FROM $table").single().toInt()

        private fun query(sql: String): List<String> = database.openHelper.readableDatabase.query(sql).use {
            buildList { while (it.moveToNext()) add(it.getString(0)) }
        }
    }

    private companion object {
        val Theme = stringPreferencesKey("theme")
        val Photo = stringPreferencesKey("profile_own_photo")
    }
}
