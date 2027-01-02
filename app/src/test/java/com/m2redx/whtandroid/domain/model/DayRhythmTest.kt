package com.m2redx.whtandroid.domain.model

import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DayRhythmTest {

    @Test
    fun `work moves a time to its end`() {
        val rhythm = DayRhythm(workDays = setOf(MONDAY), workStart = LocalTime.of(9, 0), workEnd = LocalTime.of(18, 0))
        fun free(day: DayOfWeek, hour: Int) = rhythm.freeTime(day, LocalTime.of(hour, 0)).hour

        assertEquals(listOf(8, 18, 18, 18), listOf(8, 9, 17, 18).map { free(MONDAY, it) })
        assertEquals(9, free(SATURDAY, 9))
        assertEquals(LocalTime.NOON, rhythm.copy(workEnd = null).freeTime(MONDAY, LocalTime.NOON))
    }

    @Test
    fun `a night shift lasts until the next morning`() {
        val rhythm = DayRhythm(workDays = setOf(FRIDAY), workStart = LocalTime.of(22, 0), workEnd = LocalTime.of(10, 0))

        assertEquals(LocalTime.of(9, 0), rhythm.freeTime(FRIDAY, LocalTime.of(9, 0)))
        assertEquals(LocalTime.of(10, 0), rhythm.freeTime(SATURDAY, LocalTime.of(9, 0)))
        // No free moment is left on that day.
        assertEquals(LocalTime.of(23, 0), rhythm.freeTime(FRIDAY, LocalTime.of(23, 0)))
    }
}
