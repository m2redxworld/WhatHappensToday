package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    val theme: Flow<ThemePreference>

    /** @throws java.io.IOException if the choice could not be saved. */
    suspend fun setTheme(theme: ThemePreference)
}
