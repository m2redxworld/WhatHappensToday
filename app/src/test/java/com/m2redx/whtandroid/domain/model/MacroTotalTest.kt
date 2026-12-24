package com.m2redx.whtandroid.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class MacroTotalTest {

    private fun eaten(macros: Macros?, halfPortions: Int = 2) =
        FoodEntry(0, LocalDate.of(2026, 12, 24), Meal.LUNCH, Food("Yemek", macros = macros), halfPortions)

    @Test
    fun `shares are of the energy and count portions`() {
        val total = listOf(eaten(Macros(10, 5, 0), halfPortions = 4), eaten(Macros(0, 5, 9), halfPortions = 1), eaten(null))
            .macroTotal()

        // 80, 50 and 40.5 kcal.
        assertEquals(MacroTotal(Macros(20, 13, 5), Macros(47, 29, 24), unknown = 1), total)
    }

    @Test
    fun `shares always add up to 100`() {
        val thirds = listOf(eaten(Macros(9, 9, 4))).macroTotal().shares
        assertEquals(Macros(34, 33, 33), thirds)
        assertEquals(Macros(0, 0, 100), listOf(eaten(Macros(0, 0, 4))).macroTotal().shares)
    }

    @Test
    fun `nothing is divided without energy`() {
        assertEquals(MacroTotal(Macros(0, 0, 0), null, 0), listOf(eaten(Macros(0, 0, 0))).macroTotal())
        assertEquals(null, listOf(eaten(null)).macroTotal().shares)
    }
}
