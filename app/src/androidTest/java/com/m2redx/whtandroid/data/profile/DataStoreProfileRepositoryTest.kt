package com.m2redx.whtandroid.data.profile

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.net.toUri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.m2redx.whtandroid.domain.model.GoogleAccount
import com.m2redx.whtandroid.domain.model.Profile
import java.io.File
import java.io.IOException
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
    private val scope = CoroutineScope(Dispatchers.IO)
    private val dataStore = PreferenceDataStoreFactory.create(scope = scope) { File(folder, "test.preferences_pb") }
    private val account = GoogleAccount("ada@example.com", "Ada Yılmaz", "Ada", "https://example.com/a=s96-c")

    @After
    fun tearDown() {
        scope.cancel()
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

    private fun repository(photoSource: PhotoSource) = DataStoreProfileRepository(
        dataStore = dataStore,
        context = object : ContextWrapper(context) {
            override fun getFilesDir() = folder
        },
        photoSource = photoSource,
    )
}
