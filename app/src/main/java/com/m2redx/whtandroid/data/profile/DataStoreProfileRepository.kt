package com.m2redx.whtandroid.data.profile

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.m2redx.whtandroid.domain.model.GoogleAccount
import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DataStoreProfileRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @param:ApplicationContext private val context: Context,
    private val photoSource: PhotoSource,
) : ProfileRepository {

    private val photoDirectory get() = File(context.filesDir, "profile")

    override val profile: Flow<Profile?> = dataStore.data
        .catch { error ->
            if (error !is IOException) throw error
            Log.e(TAG, "Could not read the profile", error)
            emit(emptyPreferences())
        }
        .map { preferences ->
            preferences[EMAIL]?.let { email ->
                Profile(
                    name = preferences[NAME] ?: email,
                    firstName = preferences[FIRST_NAME],
                    email = email,
                    photoPath = preferences[PHOTO]?.let { File(photoDirectory, it).path },
                )
            }
        }
        .distinctUntilChanged()

    override suspend fun connect(account: GoogleAccount) {
        disconnect()
        dataStore.edit {
            it[EMAIL] = account.email
            account.name?.ifBlank { null }?.let { name -> it[NAME] = name }
            account.firstName?.ifBlank { null }?.let { name -> it[FIRST_NAME] = name }
        }
        if (account.photoUrl != null) savePhoto(account.email, account.photoUrl)
    }

    private suspend fun savePhoto(email: String, url: String) {
        try {
            val bytes = photoSource.load(url.replace(PHOTO_SIZE, "=s$PHOTO_PIXELS-c"))
            // A new name each time, so that a new photo is noticed.
            val file = File(photoDirectory, UUID.randomUUID().toString())
            withContext(Dispatchers.IO) {
                photoDirectory.mkdirs()
                file.writeBytes(bytes)
            }
            dataStore.edit {
                // The user may have disconnected meanwhile.
                if (it[EMAIL] == email) it[PHOTO] = file.name else file.delete()
            }
        } catch (e: IOException) {
            Log.w(TAG, "Continuing without a profile photo", e)
        }
    }

    override suspend fun disconnect() {
        dataStore.edit { preferences -> listOf(EMAIL, NAME, FIRST_NAME, PHOTO).forEach { preferences.remove(it) } }
        withContext(Dispatchers.IO) {
            if (!photoDirectory.deleteRecursively()) throw IOException("Could not delete the profile photo")
        }
    }

    private companion object {
        const val TAG = "ProfileRepository"

        /** Enough for the largest place it is shown in, on the sharpest screens. */
        const val PHOTO_PIXELS = 256

        /** Google's photo addresses end in the size, 96 pixels unless changed. */
        val PHOTO_SIZE = Regex("=s\\d+-c$")
        val EMAIL = stringPreferencesKey("profile_email")
        val NAME = stringPreferencesKey("profile_name")
        val FIRST_NAME = stringPreferencesKey("profile_first_name")
        val PHOTO = stringPreferencesKey("profile_photo")
    }
}
