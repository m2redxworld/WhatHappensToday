package com.m2redx.whtandroid.presentation.settings

import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.account.GoogleSignIn
import com.m2redx.whtandroid.domain.model.CalendarSettings
import com.m2redx.whtandroid.domain.model.DeviceCalendar
import com.m2redx.whtandroid.domain.model.ReminderSettings
import com.m2redx.whtandroid.domain.model.ThemePreference
import com.m2redx.whtandroid.domain.reminder.ReminderNotifier
import com.m2redx.whtandroid.domain.repository.DeviceCalendarRepository
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import com.m2redx.whtandroid.presentation.account.GoogleConnection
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
    val account: AccountUiState = AccountUiState(),
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val calendarRepository: DeviceCalendarRepository,
    private val profileRepository: ProfileRepository,
    private val googleSignIn: GoogleSignIn,
    private val reminderNotifier: ReminderNotifier,
) : ViewModel() {

    private val calendars = MutableStateFlow(emptyList<DeviceCalendar>())

    private val connection = GoogleConnection(googleSignIn, profileRepository)

    private val account = combine(profileRepository.profile, connection.state, ::AccountUiState)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.theme,
        settingsRepository.reminders,
        settingsRepository.calendar,
        calendars,
        account,
        ::SettingsUiState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setTheme(theme: ThemePreference) = save { settingsRepository.setTheme(theme) }

    fun setReminders(settings: ReminderSettings) = save { settingsRepository.setReminders(settings) }

    fun tryAlarm() = reminderNotifier.showExample()

    fun setCalendar(settings: CalendarSettings) = save { settingsRepository.setCalendar(settings) }

    /** Call again after the user may have given access. */
    fun loadCalendars() {
        viewModelScope.launch { calendars.value = calendarRepository.getCalendars() }
    }

    /** @param activity only used while the account chooser is open. */
    fun connectGoogle(activity: Activity) {
        viewModelScope.launch { connection.connect(activity) }
    }

    fun disconnectGoogle() = save {
        profileRepository.disconnect()
        googleSignIn.forgetAccount()
    }

    private fun save(change: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                change()
            } catch (e: IOException) {
                // The screen visibly stays on the old choice.
                Log.e(TAG, "Could not save a setting", e)
            }
        }
    }

    private companion object {
        const val TAG = "SettingsViewModel"
    }
}
