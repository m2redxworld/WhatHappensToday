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
}
