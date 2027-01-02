package com.m2redx.whtandroid.data.suggestion

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.m2redx.whtandroid.domain.model.DayRhythm
import com.m2redx.whtandroid.domain.repository.SuggestionRepository
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class DataStoreSuggestionRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SuggestionRepository {

    private val saved: Flow<Preferences> = dataStore.data
        .catch { error ->
            if (error !is IOException) throw error
            Log.e(TAG, "Could not read what suggestions are based on", error)
            emit(emptyPreferences())
        }

    override val rhythm: Flow<DayRhythm> = saved
        .map { preferences ->
            fun time(key: Preferences.Key<Int>) = preferences[key]?.let { LocalTime.of(it / 60, it % 60) }
            DayRhythm(
                wakeUp = time(WAKE_UP),
                bedtime = time(BEDTIME),
                breakfast = time(BREAKFAST),
                lunch = time(LUNCH),
                dinner = time(DINNER),
                waterGlasses = preferences[WATER],
                medicines = preferences[MEDICINES]?.lines().orEmpty(),
                workDays = DayOfWeek.entries.filter { it.name in preferences[WORK_DAYS].orEmpty() }.toSet(),
                workStart = time(WORK_START),
                workEnd = time(WORK_END),
            )
        }
        .distinctUntilChanged()

    override suspend fun setRhythm(rhythm: DayRhythm) {
        dataStore.edit {
            it.setOrRemove(WAKE_UP, rhythm.wakeUp?.minuteOfDay)
            it.setOrRemove(BEDTIME, rhythm.bedtime?.minuteOfDay)
            it.setOrRemove(BREAKFAST, rhythm.breakfast?.minuteOfDay)
            it.setOrRemove(LUNCH, rhythm.lunch?.minuteOfDay)
            it.setOrRemove(DINNER, rhythm.dinner?.minuteOfDay)
            it.setOrRemove(WATER, rhythm.waterGlasses)
            it.setOrRemove(MEDICINES, rhythm.medicines.takeIf { names -> names.isNotEmpty() }?.joinToString("\n"))
            it.setOrRemove(WORK_DAYS, rhythm.workDays.map { day -> day.name }.toSet().ifEmpty { null })
            it.setOrRemove(WORK_START, rhythm.workStart?.minuteOfDay)
            it.setOrRemove(WORK_END, rhythm.workEnd?.minuteOfDay)
        }
    }

    override suspend fun setWaterGoal(glasses: Int?) {
        dataStore.edit { it.setOrRemove(WATER, glasses) }
    }

    override val accepted: Flow<Set<String>> = saved.map { it[ACCEPTED].orEmpty() }.distinctUntilChanged()

    override suspend fun accept(key: String) {
        dataStore.edit { it[ACCEPTED] = it[ACCEPTED].orEmpty() + key }
    }

    override val dismissed: Flow<Set<String>> = saved.map { it[DISMISSED].orEmpty() }.distinctUntilChanged()

    override suspend fun dismiss(key: String) {
        dataStore.edit { it[DISMISSED] = it[DISMISSED].orEmpty() + key }
    }

    override suspend fun restoreDismissed() {
        dataStore.edit { it.remove(DISMISSED) }
    }

    private val LocalTime.minuteOfDay: Int get() = hour * 60 + minute

    private fun <T : Any> MutablePreferences.setOrRemove(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else this[key] = value
    }

    private companion object {
        const val TAG = "SuggestionRepository"
        val WAKE_UP = intPreferencesKey("rhythm_wake_up")
        val BEDTIME = intPreferencesKey("rhythm_bedtime")
        val BREAKFAST = intPreferencesKey("rhythm_breakfast")
        val LUNCH = intPreferencesKey("rhythm_lunch")
        val DINNER = intPreferencesKey("rhythm_dinner")
        val WATER = intPreferencesKey("rhythm_water_glasses")
        val MEDICINES = stringPreferencesKey("rhythm_medicines")
        val WORK_DAYS = stringSetPreferencesKey("rhythm_work_days")
        val WORK_START = intPreferencesKey("rhythm_work_start")
        val WORK_END = intPreferencesKey("rhythm_work_end")
        val ACCEPTED = stringSetPreferencesKey("suggestions_accepted")
        val DISMISSED = stringSetPreferencesKey("suggestions_dismissed")
    }
}
