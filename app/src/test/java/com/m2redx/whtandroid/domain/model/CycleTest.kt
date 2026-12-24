package com.m2redx.whtandroid.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CycleTest {

    private val today = LocalDate.of(2026, 12, 24)

    private fun period(daysAgo: Long, length: Long? = 5) =
        today.minusDays(daysAgo).let { Period(it, length?.let { days -> it.plusDays(days - 1) }) }

    @Test
    fun `assumes usual lengths until there are two periods`() {
        assertNull(emptyList<Period>().forecast(today))
        assertEquals(
            CycleForecast(28, 5, today.plusDays(18), isPersonal = false),
            listOf(period(10, length = null)).forecast(today),
        )
    }

    @Test
    fun `takes the average, without gaps where a period is missing`() {
        val periods = listOf(period(10, 4), period(40, 6), period(72, 5), period(172, 5))
        assertEquals(CycleForecast(31, 5, today.plusDays(21), isPersonal = true), periods.forecast(today))
    }

    @Test
    fun `an old entry says nothing about today`() {
        assertEquals(today.minusDays(27), listOf(period(55)).forecast(today)?.nextStart)
        assertNull(listOf(period(56)).forecast(today))
        assertEquals(setOf(CycleDay.ENTERED), listOf(period(56)).toCycleDays(today).values.toSet())
    }

    @Test
    fun `an ongoing period fills up to today and is expected to go on`() {
        val days = listOf(period(1, length = null)).toCycleDays(today)
        assertEquals(CycleDay.ENTERED, days[today])
        assertEquals(CycleDay.EXPECTED, days[today.plusDays(3)])
        assertNull(days[today.plusDays(4)])
        assertEquals(CycleDay.EXPECTED, days[today.plusDays(27)])
        assertEquals(CycleDay.EXPECTED, days[today.plusDays(27 + 56)])
        assertNull(days[today.plusDays(27 + 84)])
    }

    @Test
    fun `an end that was forgotten does not go on forever`() {
        assertTrue(period(13, length = null).isOngoing(today))
        assertFalse(period(14, length = null).isOngoing(today))
        assertFalse(period(3, length = 2).isOngoing(today))
        assertNull(listOf(period(14, length = null)).toCycleDays(today)[today.minusDays(13)])
    }

    @Test
    fun `periods on the same days overlap`() {
        assertTrue(period(10).overlaps(period(6)))
        assertFalse(period(10).overlaps(period(5)))
        assertTrue(period(8, length = null).overlaps(period(10)))
    }
}
