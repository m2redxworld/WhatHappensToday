package com.m2redx.whtandroid.data.reminder

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import com.m2redx.whtandroid.domain.reminder.ReminderHistory
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Storage errors are logged only: at worst a reminder is shown again, and the next one must still be scheduled. */
class DataStoreReminderHistory @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : ReminderHistory {

    override suspend fun lastCheck(): Instant? = try {
        dataStore.data.first()[LAST_CHECK]?.let(Instant::ofEpochMilli)
    } catch (e: IOException) {
        Log.e(TAG, "Could not read the last reminder check", e)
        null
    }

    override suspend fun setLastCheck(at: Instant?) {
        try {
            dataStore.edit { if (at == null) it.remove(LAST_CHECK) else it[LAST_CHECK] = at.toEpochMilli() }
        } catch (e: IOException) {
            Log.e(TAG, "Could not save the last reminder check", e)
        }
    }

    override suspend fun lastSummary(): LocalDate? = try {
        dataStore.data.first()[LAST_SUMMARY]?.let(LocalDate::ofEpochDay)
    } catch (e: IOException) {
        Log.e(TAG, "Could not read the day of the last summary", e)
        null
    }

    override suspend fun setLastSummary(day: LocalDate?) {
        try {
            dataStore.edit { if (day == null) it.remove(LAST_SUMMARY) else it[LAST_SUMMARY] = day.toEpochDay() }
        } catch (e: IOException) {
            Log.e(TAG, "Could not save the day of the last summary", e)
        }
    }

    private companion object {
        const val TAG = "ReminderHistory"
        val LAST_SUMMARY = longPreferencesKey("last_summary_day")
        val LAST_CHECK = longPreferencesKey("last_reminder_check")
    }
}
