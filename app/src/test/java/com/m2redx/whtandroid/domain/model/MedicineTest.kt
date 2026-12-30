package com.m2redx.whtandroid.domain.model

import com.m2redx.whtandroid.presentation.medicine.toHalves
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MedicineTest {

    private val twice = listOf(LocalTime.of(8, 0), LocalTime.of(20, 0))

    @Test
    fun `what is left lasts as long as the doses take`() {
        val medicine = Medicine("a", "a", halvesPerDose = 1, remainingHalves = 13, times = twice)

        assertEquals(6, medicine.daysLeft)
        assertFalse(medicine.isRunningLow)
        assertTrue(medicine.copy(remainingHalves = 11).isRunningLow)
        // Three days a week.
        assertEquals(30, medicine.copy(dosesPerWeek = 3).daysLeft)
    }

    @Test
    fun `without a count or a time nobody knows`() {
        assertNull(Medicine("a", "a", 2, remainingHalves = null, times = twice).daysLeft)
        assertNull(Medicine("a", "a", 2, remainingHalves = 4, times = emptyList()).daysLeft)
        assertFalse(Medicine("a", "a", 2, remainingHalves = null, times = twice).isRunningLow)
    }

    @Test
    fun `pieces are read with a comma or a point`() {
        assertEquals(listOf(24, 25, 25, 1), listOf("12", "12,5", " 12.5", "0,5").map { it.toHalves() })
        listOf("", "x", "1,2", "1,5,5", "99999").forEach { assertNull(it, it.toHalves()) }
    }
}
