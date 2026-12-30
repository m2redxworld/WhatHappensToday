package com.m2redx.whtandroid.domain.plan

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventType
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreaksTest {

    /** A Thursday. */
    private val today = LocalDate.of(2026, 12, 24)

    @Test
    fun `today does not break a streak while it is still open`() {
        val done = days(1, 2, 3)

        assertEquals(3, daily().toHabit(done, today)!!.current)
        assertEquals(4, daily().toHabit(done + today, today)!!.current)
        assertEquals(0, daily().toHabit(days(2, 3), today)!!.current)
    }

    @Test
    fun `the longest streak is remembered`() {
        val habit = daily().toHabit(days(1, 5, 6, 7, 8), today)!!

        assertEquals(1, habit.current)
        assertEquals(4, habit.best)
        assertEquals(11, habit.due.size)
    }

    @Test
    fun `days without a turn are passed over`() {
        val weekly = event("FREQ=WEEKLY;BYDAY=MO,TH")

        // Last Thursday, Monday and today.
        val done = days(7, 3, 0)
        assertEquals(3, weekly.streakOn(today, done))
        assertEquals(3, weekly.toHabit(done, today)!!.current)
        // Something done on a day that no longer belongs to it does not count.
        assertEquals(3, weekly.streakOn(today, done + days(1)))
    }

    @Test
    fun `a streak on an earlier day is what it was then`() {
        val done = days(0, 1, 2, 3)

        assertEquals(2, daily().streakOn(today.minusDays(2), done))
        assertEquals(4, daily().streakOn(today, done))
        assertEquals(0, daily().streakOn(today, emptySet()))
    }

    @Test
    fun `what was done before the plan was moved still counts`() {
        val moved = event("FREQ=DAILY", start = today)

        assertEquals(3, moved.toHabit(days(1, 2, 3), today)!!.current)
    }

    @Test
    fun `only what repeats and can be completed is a habit`() {
        assertNull(event(null).toHabit(emptySet(), today))
        assertNull(daily().copy(type = EventType.EVENT).toHabit(emptySet(), today))
    }

    private fun days(vararg ago: Long) = ago.map { today.minusDays(it) }.toSet()

    private fun daily() = event("FREQ=DAILY")

    private fun event(rule: String?, start: LocalDate = today.minusDays(10)) = Event(
        id = "a",
        title = "a",
        description = null,
        type = EventType.ROUTINE,
        startAt = start.atTime(9, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
        endAt = null,
        isAllDay = false,
        timezone = "UTC",
        recurrenceRule = rule,
        reminderMinutesBefore = null,
        isCompleted = false,
        createdAt = 0,
        updatedAt = 0,
    )
}
