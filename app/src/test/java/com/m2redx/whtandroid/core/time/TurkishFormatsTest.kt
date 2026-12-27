package com.m2redx.whtandroid.core.time

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class TurkishFormatsTest {

    @Test
    fun `dates are Turkish whatever the device language is`() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            assertEquals("22 Aralık Salı", LocalDate.of(2026, 12, 22).toDayText())
            assertEquals("09:05", LocalTime.of(9, 5).toTimeText())
            assertEquals("Aralık", YearMonth.of(2026, 12).toMonthName())
            assertEquals(
                listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"),
                DayOfWeek.entries.map { it.toShortDayName() },
            )
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun `days of the month get the ending they are spoken with`() {
        val expected = "1’i 2’si 3’ü 4’ü 5’i 6’sı 7’si 8’i 9’u 10’u 11’i 16’sı 20’si 21’i 29’u 30’u 31’i"
        val days = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 16, 20, 21, 29, 30, 31)
        assertEquals(expected, days.joinToString(" ") { it.withPossessive() })
    }
}
