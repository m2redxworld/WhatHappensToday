package com.m2redx.whtandroid.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.m2redx.whtandroid.domain.model.CalendarSettings
import com.m2redx.whtandroid.domain.model.ReminderSettings
import com.m2redx.whtandroid.domain.model.ThemePreference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreSettingsRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `follows the system until the user chooses`() = runBlocking {
        withRepository { assertEquals(ThemePreference.SYSTEM, it.theme.first()) }
    }

    @Test
    fun `choice survives reopening the file`() = runBlocking {
        withRepository { it.setTheme(ThemePreference.DARK) }

        withRepository { assertEquals(ThemePreference.DARK, it.theme.first()) }
    }

    @Test
    fun `no default reminder is remembered as a choice`() = runBlocking {
        withRepository { assertEquals(ReminderSettings(isEnabled = true, defaultMinutesBefore = 15), it.reminders.first()) }
        val none = ReminderSettings(isEnabled = false, defaultMinutesBefore = null, isAlarm = false)

        withRepository { it.setReminders(none) }

        withRepository { assertEquals(none, it.reminders.first()) }
    }

    @Test
    fun `calendar choice is remembered, even when nothing is selected`() = runBlocking {
        withRepository { assertEquals(CalendarSettings(isEnabled = false, selectedIds = null), it.calendar.first()) }

        listOf(setOf(3L, 7L), emptySet(), null).forEach { ids ->
            withRepository { it.setCalendar(CalendarSettings(isEnabled = true, selectedIds = ids)) }
            withRepository { assertEquals(CalendarSettings(isEnabled = true, selectedIds = ids), it.calendar.first()) }
        }
    }

    /** Only one DataStore may use a file at a time, so each block gets its own and closes it. */
    private suspend fun withRepository(block: suspend (DataStoreSettingsRepository) -> Unit) {
        val job = Job()
        val dataStore = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) {
            folder.root.resolve("settings.preferences_pb")
        }
        try {
            block(DataStoreSettingsRepository(dataStore))
        } finally {
            job.cancelAndJoin()
        }
    }
}
