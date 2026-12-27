package com.m2redx.whtandroid.domain.recurrence

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OccurrenceCalculatorTest {

    private val calculator = OccurrenceCalculator()
    private val monday = LocalDate.of(2026, 12, 21)

    @Test
    fun `one-off event appears only on its day`() {
        val event = event(start = monday.atTime(10, 0), end = monday.atTime(11, 0))

        val occurrence = between(event, monday, monday.plusDays(6)).single()

        assertEquals(monday, occurrence.date)
        assertEquals(instant(monday.atTime(10, 0)), occurrence.startAt)
        assertEquals(instant(monday.atTime(11, 0)), occurrence.endAt)
        assertTrue(between(event, monday.plusDays(1), monday.plusDays(6)).isEmpty())
        assertTrue(between(event, monday.minusDays(6), monday.minusDays(1)).isEmpty())
    }

    @Test
    fun `range includes both ends of the day`() {
        listOf(LocalTime.MIDNIGHT, LocalTime.of(23, 59)).forEach { time ->
            assertEquals(1, between(event(start = monday.atTime(time)), monday, monday).size)
        }
    }

    @Test
    fun `event without a date has no occurrences`() {
        assertTrue(between(event(start = null), monday, monday.plusYears(1)).isEmpty())
    }

    @Test
    fun `daily event starts on its first day and has no end`() {
        val event = event(start = monday.atTime(8, 0), rule = "FREQ=DAILY")

        assertEquals(
            listOf(monday, monday.plusDays(1), monday.plusDays(2)),
            between(event, monday.minusDays(3), monday.plusDays(2)).map { it.date },
        )
        val later = monday.plusYears(3)
        assertEquals(listOf(later), between(event, later, later).map { it.date })
    }

    @Test
    fun `weekly event appears only on the chosen days`() {
        val event = event(start = monday.atTime(14, 0), rule = "FREQ=WEEKLY;BYDAY=MO,FR")

        assertEquals(
            listOf(monday, monday.plusDays(4), monday.plusDays(7)),
            between(event, monday, monday.plusDays(8)).map { it.date },
        )
    }

    @Test
    fun `monthly event comes every month from its first day on`() {
        val event = event(start = LocalDate.of(2027, 1, 31).atTime(9, 0), rule = "FREQ=MONTHLY;BYMONTHDAY=28,29,30,31;BYSETPOS=-1")

        assertEquals(
            listOf("2027-01-31", "2027-02-28", "2027-03-31"),
            between(event, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 4, 15)).map { "${it.date}" },
        )
    }

    @Test
    fun `completing one day leaves the other days open`() {
        val event = event(start = monday.atTime(8, 0), rule = "FREQ=DAILY", isCompleted = true)

        val occurrences = calculator.occurrencesBetween(
            event, monday, monday.plusDays(2), ISTANBUL, completedDates = setOf(monday.plusDays(1)),
        )

        assertEquals(listOf(false, true, false), occurrences.map { it.isCompleted })
    }

    @Test
    fun `one-off event uses its own completion flag`() {
        val event = event(start = monday.atTime(8, 0), isCompleted = true)

        assertTrue(between(event, monday, monday).single().isCompleted)
    }

    @Test
    fun `recurring event keeps its local time and length across daylight saving`() {
        val saturday = LocalDate.of(2026, 3, 28) // Berlin moves its clocks forward on the 29th.
        val event = event(
            start = saturday.atTime(8, 0),
            end = saturday.atTime(8, 30),
            rule = "FREQ=DAILY",
            zone = BERLIN,
        )

        val occurrences = calculator.occurrencesBetween(event, saturday, saturday.plusDays(1), BERLIN)

        assertEquals(
            listOf(Instant.parse("2026-03-28T07:00:00Z"), Instant.parse("2026-03-29T06:00:00Z")),
            occurrences.map { it.startAt },
        )
        assertEquals(Instant.parse("2026-03-29T06:30:00Z"), occurrences.last().endAt)
    }

    @Test
    fun `timed event moves to the viewer's day but keeps its scheduled day`() {
        val event = event(start = monday.atTime(1, 0), rule = "FREQ=WEEKLY;BYDAY=MO")
        val sunday = monday.minusDays(1)

        val occurrence = calculator.occurrencesBetween(event, sunday, sunday, NEW_YORK).single()

        assertEquals(sunday, occurrence.date)
        assertEquals(monday, occurrence.scheduledDate)
    }

    @Test
    fun `all-day event stays on its day in every zone and has no time`() {
        val event = event(start = monday.atStartOfDay(), end = monday.atTime(23, 59), isAllDay = true)

        val occurrence = calculator.occurrencesBetween(event, monday, monday, NEW_YORK).single()

        assertNull(occurrence.startAt)
        assertNull(occurrence.endAt)
    }

    @Test
    fun `unsupported rule falls back to the first day`() {
        val event = event(start = monday.atTime(8, 0), rule = "FREQ=MONTHLY")

        assertEquals(listOf(monday), between(event, monday, monday.plusYears(1)).map { it.date })
    }

    @Test
    fun `unknown zone falls back to the viewer's zone`() {
        val event = event(start = monday.atTime(8, 0)).copy(timezone = "Mars/Olympus")

        assertEquals(monday, between(event, monday, monday).single().scheduledDate)
    }

    private fun between(event: Event, from: LocalDate, to: LocalDate) =
        calculator.occurrencesBetween(event, from, to, ISTANBUL)

    private fun instant(time: LocalDateTime, zone: ZoneId = ISTANBUL): Instant = time.atZone(zone).toInstant()

    private fun event(
        start: LocalDateTime?,
        end: LocalDateTime? = null,
        rule: String? = null,
        zone: ZoneId = ISTANBUL,
        isAllDay: Boolean = false,
        isCompleted: Boolean = false,
    ) = Event(
        id = "id",
        title = "Vitamin al",
        description = null,
        type = EventType.ROUTINE,
        startAt = start?.let { instant(it, zone).toEpochMilli() },
        endAt = end?.let { instant(it, zone).toEpochMilli() },
        isAllDay = isAllDay,
        timezone = zone.id,
        recurrenceRule = rule,
        reminderMinutesBefore = null,
        isCompleted = isCompleted,
        createdAt = 0,
        updatedAt = 0,
    )

    private companion object {
        val ISTANBUL: ZoneId = ZoneId.of("Europe/Istanbul")
        val BERLIN: ZoneId = ZoneId.of("Europe/Berlin")
        val NEW_YORK: ZoneId = ZoneId.of("America/New_York")
    }
}
