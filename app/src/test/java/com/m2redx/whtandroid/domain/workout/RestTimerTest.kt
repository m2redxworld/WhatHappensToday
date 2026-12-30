package com.m2redx.whtandroid.domain.workout

import com.m2redx.whtandroid.testing.FakeRestAlarm
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RestTimerTest {

    private var now = Instant.parse("2026-12-24T12:00:00Z")
    private val alarm = FakeRestAlarm()
    private val timer = RestTimer(
        alarm,
        object : Clock() {
            override fun instant() = now
            override fun getZone(): ZoneId = ZoneOffset.UTC
            override fun withZone(zone: ZoneId) = this
        },
    )

    @Test
    fun `it can be made longer and stopped`() {
        timer.start(90)
        timer.extend(15)
        assertEquals(now.plusSeconds(105), alarm.at)
        assertEquals(alarm.at, timer.endsAt.value)

        timer.stop()
        assertNull(alarm.at)
        assertNull(timer.endsAt.value)
        timer.extend(15)
        assertNull(alarm.at)
    }

    @Test
    fun `an alarm that comes late does not end the next rest`() {
        timer.start(60)
        now = now.plusSeconds(60)
        timer.start(60)
        timer.onEnded()
        assertEquals(now.plusSeconds(60), timer.endsAt.value)

        now = now.plusSeconds(60)
        timer.onEnded()
        assertNull(timer.endsAt.value)
    }
}
