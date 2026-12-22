package com.m2redx.whtandroid.data.settings

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.m2redx.whtandroid.domain.model.ThemePreference
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val theme: Flow<ThemePreference> = dataStore.data
        .catch { error ->
            if (error !is IOException) throw error
            Log.e(TAG, "Could not read settings, using defaults", error)
            emit(emptyPreferences())
        }
        .map { preferences ->
            ThemePreference.entries.find { it.name == preferences[THEME] } ?: ThemePreference.SYSTEM
        }
        .distinctUntilChanged()

    override suspend fun setTheme(theme: ThemePreference) {
        dataStore.edit { it[THEME] = theme.name }
    }

    private companion object {
        const val TAG = "SettingsRepository"
        val THEME = stringPreferencesKey("theme")
    }
}
