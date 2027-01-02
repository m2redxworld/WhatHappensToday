package com.m2redx.whtandroid.data.profile

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.net.toUri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.m2redx.whtandroid.data.backup.BackupSettings
import com.m2redx.whtandroid.data.local.WhtDatabase
import com.m2redx.whtandroid.data.repository.OfflineWeightRepository
import com.m2redx.whtandroid.domain.model.Activity
import com.m2redx.whtandroid.domain.model.Allergen
import com.m2redx.whtandroid.domain.model.BloodType
import com.m2redx.whtandroid.domain.model.BodyGoal
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.Diet
import com.m2redx.whtandroid.domain.model.EatingHabits
import com.m2redx.whtandroid.domain.model.Gender
import com.m2redx.whtandroid.domain.model.GoogleAccount
import com.m2redx.whtandroid.domain.model.HealthInfo
import com.m2redx.whtandroid.domain.model.PersonalDetails
import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.domain.model.WeightAim
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** Works in a folder of its own, so a profile already on the device is left alone. */
class DataStoreProfileRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val folder = File(context.cacheDir, "profile-test-${UUID.randomUUID()}").apply { mkdirs() }
    private val database = Room.inMemoryDatabaseBuilder(context, WhtDatabase::class.java).build()
    private val scope = CoroutineScope(Dispatchers.IO)
    private val dataStore = PreferenceDataStoreFactory.create(scope = scope) { File(folder, "test.preferences_pb") }
    private val account = GoogleAccount("ada@example.com", "Ada Yılmaz", "Ada", "https://example.com/a=s96-c")

    @After
    fun tearDown() {
        scope.cancel()
        database.close()
        folder.deleteRecursively()
    }

    @Test
    fun photoIsKeptOnTheDeviceUntilDisconnected() = runBlocking {
        val requested = mutableListOf<String>()
        val repository = repository {
            requested += it
            byteArrayOf(1, 2, 3)
        }

        repository.connect(account)

        val photo = File(checkNotNull(repository.profile.first()?.photoPath))
        assertArrayEquals(byteArrayOf(1, 2, 3), photo.readBytes())
        assertEquals(listOf("https://example.com/a=s256-c"), requested)

        repository.disconnect()

        assertNull(repository.profile.first())
        assertFalse(photo.exists())
    }

    @Test
    fun profileWorksWithoutAPhoto() = runBlocking {
        val repository = repository { throw IOException("offline") }

        repository.connect(account)

        assertEquals(Profile("Ada Yılmaz", "Ada", "ada@example.com", photoPath = null), repository.profile.first())
    }

    @Test
    fun whatTheUserEnteredGoesBeforeTheAccountAndStays() = runBlocking {
        val repository = repository { byteArrayOf(1, 2, 3) }
        val picked = File(folder, "picked.png")
        picked.outputStream().use {
            Bitmap.createBitmap(900, 600, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        repository.connect(account)

        repository.setOwnName("Ada Lovelace")
        repository.setOwnPhoto(picked.toUri().toString())

        val profile = checkNotNull(repository.profile.first())
        assertEquals("Ada Lovelace" to "Ada", profile.name to profile.firstName)
        val photo = BitmapFactory.decodeFile(profile.photoPath)
        assertEquals(256 to 256, photo.width to photo.height)

        repository.disconnect()
        assertEquals(profile.copy(email = null), repository.profile.first())

        assertThrows(IOException::class.java) {
            runBlocking { repository.setOwnPhoto(File(folder, "missing").toUri().toString()) }
        }
        repository.setOwnPhoto(null)
        repository.setOwnName(null)
        assertNull(repository.profile.first())
        assertFalse(File(checkNotNull(profile.photoPath)).exists())
    }

    @Test
    fun bodyIsKeptAndCanBeCleared() = runBlocking {
        val repository = repository { throw IOException("offline") }
        assertEquals(BodyInfo() to false, repository.body.first() to repository.isWelcomed.first())

        val body = BodyInfo(Gender.FEMALE, LocalDate.of(1965, 2, 5), 170, 70.5)
        repository.setBody(body)
        repository.setWelcomed()
        repository.disconnect()
        assertEquals(body to true, repository.body.first() to repository.isWelcomed.first())

        // The weights have a history of their own.
        repository.setBody(BodyInfo(heightCm = 171))
        assertEquals(BodyInfo(heightCm = 171, weightKg = 70.5), repository.body.first())
        assertEquals(1, database.weightDao().observeWeights().first().size)
    }

    @Test
    fun detailsAreKeptAndCanBeCleared() = runBlocking {
        val repository = repository { throw IOException("offline") }
        assertEquals(PersonalDetails(), repository.details.first())

        val details = PersonalDetails(
            BodyGoal(Activity.HIGH, WeightAim.GAIN, 82.5),
            EatingHabits(Diet.VEGAN, setOf(Allergen.NUTS, Allergen.SOY), listOf("Patlıcan", "Mantar")),
            HealthInfo(BloodType.O_NEGATIVE, "Astım", "Penisilin", "Ada", "+90 500 000 00 00"),
        )
        repository.setDetails(details)
        assertEquals(details, repository.details.first())
        // Fails for a type that backups do not know.
        BackupSettings.from(dataStore.data.first())

        repository.setDetails(PersonalDetails())
        assertEquals(PersonalDetails(), repository.details.first())
        assertEquals(emptySet<Any>(), dataStore.data.first().asMap().keys)
    }

    private fun repository(photoSource: PhotoSource) = DataStoreProfileRepository(
        dataStore = dataStore,
        context = object : ContextWrapper(context) {
            override fun getFilesDir() = folder
        },
        photoSource = photoSource,
        weightRepository = OfflineWeightRepository(database.weightDao()),
        clock = Clock.systemUTC(),
    )
}
