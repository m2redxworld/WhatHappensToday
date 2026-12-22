package com.m2redx.whtandroid.domain.model

import java.time.DayOfWeek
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
    fun `accepts the RRULE prefix`() {
        assertEquals(RecurrenceRule.Daily, RecurrenceRule.parse("RRULE:FREQ=DAILY"))
    }

    @Test
    fun `rejects malformed and unsupported rules`() {
        listOf(
            "",
            "nonsense",
            "FREQ=MONTHLY",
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
