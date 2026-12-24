package com.m2redx.whtandroid.presentation.health

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartScaleTest {

    @Test
    fun `bars start at zero and end on a round number`() {
        assertEquals(listOf(0.0, 5.0, 10.0, 15.0), ticks(11.0, 3.0, startAtZero = true))
        assertEquals(listOf(0.0, 1.0), ticks(1.0, startAtZero = true))
        assertEquals(listOf(0.0, 1000.0, 2000.0, 3000.0), ticks(2840.0, startAtZero = true))
    }

    @Test
    fun `every value fits between the ends`() {
        val samples = listOf(listOf(60.0, 70.0), listOf(5.0), listOf(0.5, 0.7), listOf(100.0, 100.0), listOf(1.0, 9_999.0))
        for (values in samples) for (startAtZero in listOf(true, false)) {
            val scale = chartScale(values, startAtZero)
            assertTrue("$values ${scale.ticks}", values.all { scale.fraction(it) in 0f..1f })
            assertTrue("$values ${scale.ticks}", scale.ticks.size in 2..7 && scale.ticks.first() >= 0)
        }
        assertTrue(ticks(60.0, 70.0, startAtZero = false).first() >= 50)
    }

    @Test
    fun `numbers are written the Turkish way`() = assertEquals("4.237,5", 4237.5.toNumberText())

    private fun ticks(vararg values: Double, startAtZero: Boolean) = chartScale(values.toList(), startAtZero).ticks
}
