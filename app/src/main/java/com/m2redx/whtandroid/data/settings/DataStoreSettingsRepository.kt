package com.m2redx.whtandroid.data.settings

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.m2redx.whtandroid.domain.model.CalendarSettings
import com.m2redx.whtandroid.domain.model.NutritionGoal
import com.m2redx.whtandroid.domain.model.ReminderSettings
import com.m2redx.whtandroid.domain.model.ThemePreference
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import java.io.IOException
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    private val preferences: Flow<Preferences> = dataStore.data
        .catch { error ->
            if (error !is IOException) throw error
            Log.e(TAG, "Could not read settings, using defaults", error)
            emit(emptyPreferences())
        }

    override val theme: Flow<ThemePreference> = preferences
        .map { preferences ->
            ThemePreference.entries.find { it.name == preferences[THEME] } ?: ThemePreference.SYSTEM
        }
        .distinctUntilChanged()

    override suspend fun setTheme(theme: ThemePreference) {
        dataStore.edit { it[THEME] = theme.name }
    }

    override val reminders: Flow<ReminderSettings> = preferences
        .map { preferences ->
            val defaults = ReminderSettings()
            ReminderSettings(
                isEnabled = preferences[REMINDERS_ENABLED] ?: defaults.isEnabled,
                defaultMinutesBefore = when (val saved = preferences[DEFAULT_REMINDER]) {
                    null -> defaults.defaultMinutesBefore
                    NO_REMINDER -> null
                    else -> saved
                },
                isAlarm = preferences[REMINDERS_RING] ?: defaults.isAlarm,
                summaryAt = preferences[SUMMARY_AT]?.let { LocalTime.of(it / 60, it % 60) },
            )
        }
        .distinctUntilChanged()

    override suspend fun setReminders(settings: ReminderSettings) {
        dataStore.edit {
            it[REMINDERS_ENABLED] = settings.isEnabled
            it[DEFAULT_REMINDER] = settings.defaultMinutesBefore ?: NO_REMINDER
            it[REMINDERS_RING] = settings.isAlarm
            if (settings.summaryAt == null) {
                it.remove(SUMMARY_AT)
            } else {
                it[SUMMARY_AT] = settings.summaryAt.hour * 60 + settings.summaryAt.minute
            }
        }
    }

    override val calendar: Flow<CalendarSettings> = preferences
        .map { preferences ->
            CalendarSettings(
                isEnabled = preferences[CALENDAR_ENABLED] ?: false,
                selectedIds = preferences[CALENDAR_IDS]?.mapNotNull { it.toLongOrNull() }?.toSet(),
            )
        }
        .distinctUntilChanged()

    override suspend fun setCalendar(settings: CalendarSettings) {
        dataStore.edit {
            it[CALENDAR_ENABLED] = settings.isEnabled
            if (settings.selectedIds == null) {
                it.remove(CALENDAR_IDS)
            } else {
                it[CALENDAR_IDS] = settings.selectedIds.map(Long::toString).toSet()
            }
        }
    }

    override val nutritionGoal: Flow<NutritionGoal> = preferences
        .map { NutritionGoal(calories = it[GOAL_CALORIES], protein = it[GOAL_PROTEIN]) }
        .distinctUntilChanged()

    override suspend fun setNutritionGoal(goal: NutritionGoal) {
        dataStore.edit {
            if (goal.calories == null) it.remove(GOAL_CALORIES) else it[GOAL_CALORIES] = goal.calories
            if (goal.protein == null) it.remove(GOAL_PROTEIN) else it[GOAL_PROTEIN] = goal.protein
        }
    }

    override val restSeconds: Flow<Int> = preferences.map { it[REST_SECONDS] ?: USUAL_REST_SECONDS }.distinctUntilChanged()

    override suspend fun setRestSeconds(seconds: Int) {
        dataStore.edit { it[REST_SECONDS] = seconds }
    }

    private companion object {
        const val TAG = "SettingsRepository"

        /** Told apart from a missing value, which means the user has not chosen yet. */
        const val NO_REMINDER = -1
        val THEME = stringPreferencesKey("theme")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDERS_RING = booleanPreferencesKey("reminders_ring")
        val SUMMARY_AT = intPreferencesKey("summary_at")
        val DEFAULT_REMINDER = intPreferencesKey("default_reminder")
        const val USUAL_REST_SECONDS = 90
        val GOAL_CALORIES = intPreferencesKey("goal_calories")
        val GOAL_PROTEIN = intPreferencesKey("goal_protein")
        val REST_SECONDS = intPreferencesKey("rest_seconds")
        val CALENDAR_ENABLED = booleanPreferencesKey("calendar_enabled")
        val CALENDAR_IDS = stringSetPreferencesKey("calendar_ids")
    }
}
