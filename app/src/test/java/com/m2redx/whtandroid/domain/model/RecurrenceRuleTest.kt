package com.m2redx.whtandroid.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class RecurrenceRuleTest {

    @Test
    fun `daily rule survives a round trip`() {
        assertEquals(RecurrenceRule.Daily, RecurrenceRule.parse(RecurrenceRule.Daily.toRRule()))
    }

    @Test
    fun `every weekday survives a round trip`() {
        val rule = RecurrenceRule.Weekly(DayOfWeek.entries.toSet())

        assertEquals("FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR,SA,SU", rule.toRRule())
        assertEquals(rule, RecurrenceRule.parse(rule.toRRule()))
    }

    @Test
    fun `monthly and yearly rules survive a round trip`() {
        val monthly = (1..31).map(RecurrenceRule::Monthly)
        val yearly = Month.entries.flatMap { month -> (1..month.maxLength()).map { RecurrenceRule.Yearly(month, it) } }
        (monthly + yearly).forEach { assertEquals(it, RecurrenceRule.parse(it.toRRule())) }

        assertEquals("FREQ=MONTHLY;BYMONTHDAY=15", RecurrenceRule.Monthly(15).toRRule())
        assertEquals("FREQ=MONTHLY;BYMONTHDAY=28,29,30;BYSETPOS=-1", RecurrenceRule.Monthly(30).toRRule())
        assertEquals("FREQ=YEARLY;BYMONTH=5;BYMONTHDAY=31", RecurrenceRule.Yearly(Month.MAY, 31).toRRule())
        assertEquals("FREQ=YEARLY;BYMONTH=2;BYMONTHDAY=28,29;BYSETPOS=-1", RecurrenceRule.Yearly(Month.FEBRUARY, 29).toRRule())
    }

    @Test
    fun `days that a month does not have move to its last day`() {
        fun days(rule: RecurrenceRule, from: String, count: Int) =
            generateSequence(rule.firstFrom(LocalDate.parse(from))) { rule.firstFrom(it.plusDays(1)) }.take(count).map { "$it" }.toList()

        assertEquals(
            listOf("2027-01-31", "2027-02-28", "2027-03-31", "2027-04-30"),
            days(RecurrenceRule.Monthly(31), "2027-01-01", 4),
        )
        assertEquals(listOf("2028-01-30", "2028-02-29", "2028-03-30"), days(RecurrenceRule.Monthly(30), "2028-01-01", 3))
        assertEquals(
            listOf("2027-02-28", "2028-02-29", "2029-02-28"),
            days(RecurrenceRule.Yearly(Month.FEBRUARY, 29), "2026-12-24", 3),
        )
    }

    @Test
    fun `accepts the RRULE prefix`() {
        assertEquals(RecurrenceRule.Daily, RecurrenceRule.parse("RRULE:FREQ=DAILY"))
    }

    @Test
    fun `rejects malformed and unsupported rules`() {
        listOf(
            "",
            "nonsense",
            "FREQ=MONTHLY",
            "FREQ=MONTHLY;BYMONTHDAY=32",
            "FREQ=MONTHLY;BYDAY=1MO",
            "FREQ=YEARLY;BYMONTH=2;BYMONTHDAY=30",
            "FREQ=DAILY;INTERVAL=2",
            "FREQ=DAILY;COUNT=5",
            "FREQ=WEEKLY",
            "FREQ=WEEKLY;BYDAY=",
            "FREQ=WEEKLY;BYDAY=MO,XX",
            "FREQ=DAILY;FREQ=DAILY",
        ).forEach { assertNull("Expected '$it' to be rejected", RecurrenceRule.parse(it)) }
    }

    @Test
    fun `weekly rule without days is not allowed`() {
        assertThrows(IllegalArgumentException::class.java) { RecurrenceRule.Weekly(emptySet()) }
    }
}
