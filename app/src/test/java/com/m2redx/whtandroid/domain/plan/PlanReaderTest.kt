package com.m2redx.whtandroid.domain.plan

import com.m2redx.whtandroid.domain.model.CalendarSettings
import com.m2redx.whtandroid.domain.model.DeviceCalendar
import com.m2redx.whtandroid.domain.model.DeviceMeeting
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.testing.FakeDeviceCalendarRepository
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeMedicineRepository
import com.m2redx.whtandroid.testing.FakeSettingsRepository
import com.m2redx.whtandroid.testing.FakeShoppingRepository
import com.m2redx.whtandroid.testing.FakeWorkoutRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanReaderTest {

    private val today = LocalDate.of(2026, 12, 23)
    private val events = FakeEventRepository()
    private val calendars = FakeDeviceCalendarRepository()
    private val settings = FakeSettingsRepository()
    private val shopping = FakeShoppingRepository()
    private val workouts = FakeWorkoutRepository()
    private val reader = PlanReader(events, calendars, settings, shopping, workouts, FakeMedicineRepository())

    @Test
    fun `meetings are sorted in between own events, but only when the user wants them`() = runTest {
        events.events.value = listOf(event("morning", 9), event("evening", 18))
        calendars.meetings.value = listOf(meeting("meeting", 14))
        assertEquals(listOf("morning", "evening"), titles())

        settings.calendar.value = CalendarSettings(isEnabled = true)

        assertEquals(listOf("morning", "meeting", "evening"), titles())
    }

    @Test
    fun `subscriptions are left out until they are picked`() {
        val own = DeviceCalendar(1, "a", "a", isOwn = true)
        val holidays = DeviceCalendar(2, "b", "a", isOwn = false)

        assertTrue(CalendarSettings().includes(own))
        assertFalse(CalendarSettings().includes(holidays))
        assertTrue(CalendarSettings(selectedIds = setOf(2)).includes(holidays))
        assertFalse(CalendarSettings(selectedIds = setOf(2)).includes(own))
    }

    private suspend fun titles() = reader.observeOccurrences(today, today, ZoneOffset.UTC).first().map { it.event.title }

    private fun at(hour: Int): Instant = today.atTime(hour, 0).toInstant(ZoneOffset.UTC)

    private fun meeting(title: String, hour: Int) = EventOccurrence(
        event = event(title, hour),
        date = today,
        scheduledDate = today,
        startAt = at(hour),
        endAt = null,
        isCompleted = false,
        meeting = DeviceMeeting(1, at(hour), at(hour)),
    )

    private fun event(title: String, hour: Int) = Event(
        id = title,
        title = title,
        description = null,
        type = EventType.EVENT,
        startAt = at(hour).toEpochMilli(),
        endAt = null,
        isAllDay = false,
        timezone = "UTC",
        recurrenceRule = null,
        reminderMinutesBefore = null,
        isCompleted = false,
        createdAt = 0,
        updatedAt = 0,
    )
}
