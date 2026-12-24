package com.m2redx.whtandroid.presentation.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.domain.model.CalendarSettings
import com.m2redx.whtandroid.domain.model.DeviceCalendar
import com.m2redx.whtandroid.domain.model.ReminderSettings
import com.m2redx.whtandroid.domain.model.ThemePreference
import com.m2redx.whtandroid.domain.repository.DeviceCalendarRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    /** Null until the saved choice is read. */
    val theme: ThemePreference? = null,
    /** Null until the saved choice is read. */
    val reminders: ReminderSettings? = null,
    /** Null until the saved choice is read. */
    val calendar: CalendarSettings? = null,
    val calendars: List<DeviceCalendar> = emptyList(),
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val calendarRepository: DeviceCalendarRepository,
) : ViewModel() {

    private val calendars = MutableStateFlow(emptyList<DeviceCalendar>())

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.theme,
        settingsRepository.reminders,
        settingsRepository.calendar,
        calendars,
        ::SettingsUiState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setTheme(theme: ThemePreference) = save { settingsRepository.setTheme(theme) }

    fun setReminders(settings: ReminderSettings) = save { settingsRepository.setReminders(settings) }

    fun setCalendar(settings: CalendarSettings) = save { settingsRepository.setCalendar(settings) }

    /** Call again after the user may have given access. */
    fun loadCalendars() {
        viewModelScope.launch { calendars.value = calendarRepository.getCalendars() }
    }

    private fun save(change: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                change()
            } catch (e: IOException) {
                // The screen visibly stays on the old choice.
                Log.e("SettingsViewModel", "Could not save a setting", e)
            }
        }
    }
}
