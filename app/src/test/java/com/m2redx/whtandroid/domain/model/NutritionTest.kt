package com.m2redx.whtandroid.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class NutritionTest {

    private val day = LocalDate.of(2026, 12, 24)

    @Test
    fun `an estimate is rounded and follows the activity`() {
        val basal = BasalMetabolism.Known(1_648)

        assertEquals(NutritionGoal(calories = 2_000, protein = 55), estimateGoal(basal, 71.5, Activity.LOW))
        assertEquals(NutritionGoal(calories = 2_900, protein = 115), estimateGoal(basal, 71.5, Activity.HIGH))
    }

    @Test
    fun `foods eaten on more than one day are frequent, the most usual first`() {
        var id = 0L
        fun entry(daysAgo: Long, name: String, calories: Int = 1) =
            FoodEntry(++id, day.minusDays(daysAgo), Meal.BREAKFAST, Food(name, calories = calories), halfPortions = 2)
        val entries = listOf(
            entry(3, "Simit", 280), entry(2, "Çay"), entry(1, "Çay"), entry(0, "çay", 5), entry(0, "Simit", 290),
            // Twice, but on one day.
            entry(0, "Muz"), entry(0, "Muz"),
        )

        assertEquals(listOf("çay" to 5, "Simit" to 290), entries.frequentFoods().map { it.name to it.calories })
    }
}
