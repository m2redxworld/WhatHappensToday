package com.m2redx.whtandroid

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.domain.model.ThemePreference
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MainViewModel @Inject constructor(settingsRepository: SettingsRepository) : ViewModel() {

    /** Null until the saved choice is read, so the app never starts in the wrong theme. */
    val theme: StateFlow<ThemePreference?> =
        settingsRepository.theme.stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
