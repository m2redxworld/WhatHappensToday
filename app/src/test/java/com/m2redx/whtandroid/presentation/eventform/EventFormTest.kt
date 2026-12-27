package com.m2redx.whtandroid.presentation.eventform

import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.RecurrenceRule
import com.m2redx.whtandroid.domain.speech.SpokenPlan
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventFormTest {

    private val zone = ZoneId.of("Europe/Istanbul")
    private val tuesday = LocalDate.of(2026, 12, 22)
    private val form = EventForm(
        title = "Dişçi",
        date = tuesday,
        // What a saved event always has.
        reminderChoice = ReminderChoice(null),
        zone = zone,
    )

    @Test
    fun `timed event is saved in its zone and reads back the same`() {
        val timed = form.copy(
            type = EventType.EVENT,
            description = "Not",
            startTime = LocalTime.of(10, 0),
            endTime = LocalTime.of(11, 30),
            repeat = Repeat.WEEKLY,
            weekDays = setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY),
        )

        val event = timed.save()

        assertEquals(Instant.parse("2026-12-22T07:00:00Z").toEpochMilli(), event.startAt)
        assertEquals("FREQ=WEEKLY;BYDAY=TU,FR", event.recurrenceRule)
        assertEquals(timed, event.toForm())
    }

    @Test
    fun `all-day and undated events read back the same`() {
        assertTrue(form.save().isAllDay)
        assertEquals(form, form.save().toForm())

        val undated = form.withDate(null)
        assertNull(undated.save().startAt)
        assertFalse(undated.save().isAllDay)
        assertEquals(undated, undated.save().toForm())
    }

    @Test
    fun `end before start falls on the next day`() {
        val overnight = form.copy(startTime = LocalTime.of(23, 0), endTime = LocalTime.of(1, 0))

        val end = ZonedDateTime.ofInstant(Instant.ofEpochMilli(overnight.save().endAt!!), zone)

        assertTrue(overnight.endsNextDay)
        assertEquals(tuesday.plusDays(1).atTime(1, 0), end.toLocalDateTime())
    }

    @Test
    fun `moving the start keeps the length`() {
        val moved = form.copy(startTime = LocalTime.of(10, 0), endTime = LocalTime.of(11, 0))
            .withStartTime(LocalTime.of(14, 30))

        assertEquals(LocalTime.of(15, 30), moved.endTime)
        assertNull(moved.withStartTime(null).endTime)
    }

    @Test
    fun `weekly repeat starts with the event's day and never loses its last day`() {
        val weekly = form.withRepeat(Repeat.WEEKLY)
        assertEquals(setOf(DayOfWeek.TUESDAY), weekly.weekDays)

        assertEquals(weekly, weekly.withWeekDayToggled(DayOfWeek.TUESDAY))
        assertEquals(setOf(DayOfWeek.WEDNESDAY), weekly.withDate(tuesday.plusDays(1)).weekDays)

        val twoDays = weekly.withWeekDayToggled(DayOfWeek.FRIDAY)
        assertEquals(twoDays.weekDays, twoDays.withDate(tuesday.plusDays(1)).weekDays)
    }

    @Test
    fun `monthly and yearly repeats follow the date`() {
        val monthly = form.withRepeat(Repeat.MONTHLY)
        assertEquals("FREQ=MONTHLY;BYMONTHDAY=22", monthly.save().recurrenceRule)
        assertEquals(monthly, monthly.save().toForm())
        val yearly = monthly.withRepeat(Repeat.YEARLY).withDate(LocalDate.of(2027, 5, 3))
        assertEquals("FREQ=YEARLY;BYMONTH=5;BYMONTHDAY=3", yearly.save().recurrenceRule)
        assertEquals(yearly, yearly.save().toForm())
        assertNull(yearly.withDate(null).recurrence)
        assertNull(yearly.withRepeat(Repeat.NONE).dayOfMonth)
    }

    @Test
    fun `a plan for the 31st can start in a shorter month`() {
        val february = LocalDate.of(2027, 2, 28)
        val spoken = form.withSchedule(SpokenPlan("Rapor", february, recurrence = RecurrenceRule.Monthly(31)))

        assertEquals(RecurrenceRule.Monthly(31), spoken.withDate(february).recurrence)
        assertEquals(spoken, spoken.save().toForm())
        assertEquals(RecurrenceRule.Monthly(1), spoken.withDate(LocalDate.of(2027, 3, 1)).recurrence)
    }

    @Test
    fun `only tasks can stay without a date`() {
        val undated = form.withDate(null)

        assertNull(undated.withType(EventType.TASK, tuesday).date)
        assertEquals(tuesday, undated.withType(EventType.EVENT, tuesday).date)
    }

    @Test
    fun `editing keeps identity and completion, except when it starts repeating`() {
        val done = form.save().copy(isCompleted = true)
        val later = Instant.ofEpochMilli(5_000)

        val renamed = done.toForm().copy(title = " Yeni ").toEvent(done, "unused", later)
        assertEquals(done.copy(title = "Yeni", updatedAt = 5_000), renamed)

        assertFalse(done.toForm().withRepeat(Repeat.DAILY).toEvent(done, "unused", later).isCompleted)
    }

    @Test
    fun `reminder follows the type and time until the user picks one`() {
        val new = form.copy(reminderChoice = null, defaultReminder = 15)
        assertNull(new.reminder)
        assertEquals(15, new.withStartTime(LocalTime.of(10, 0)).reminder)
        assertEquals(0, new.withType(EventType.REMINDER, tuesday).reminder)

        val none = new.copy(reminderChoice = ReminderChoice(null))
        assertNull(none.withStartTime(LocalTime.of(10, 0)).reminder)
        assertNull(new.withDate(null).reminder)
    }

    @Test
    fun `all-day reminders are at nine, on the day or whole days before`() {
        val hourBefore = form.copy(startTime = LocalTime.of(14, 0), reminderChoice = ReminderChoice(60))
        assertEquals(tuesday.atTime(13, 0), hourBefore.reminderAt?.toLocalDateTime())
        assertEquals(tuesday.atTime(9, 0), hourBefore.withStartTime(null).reminderAt?.toLocalDateTime())

        val dayBefore = form.copy(reminderChoice = ReminderChoice(24 * 60))
        assertEquals(tuesday.minusDays(1).atTime(9, 0), dayBefore.reminderAt?.toLocalDateTime())
    }

    private fun EventForm.save() = toEvent(existing = null, newId = "id", now = Instant.ofEpochMilli(1_000))
}
