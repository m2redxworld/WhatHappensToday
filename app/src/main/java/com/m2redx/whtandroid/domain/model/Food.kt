package com.m2redx.whtandroid.domain.model

import java.time.LocalDate

enum class Meal { BREAKFAST, LUNCH, DINNER, SNACK }

/**
 * @property portion what one portion is, such as "1 dilim (30 g)"; null when the user did not say.
 * @property calories kilocalories in one portion, always an estimate; null when unknown.
 */
data class Food(val name: String, val portion: String? = null, val calories: Int? = null)

/** Something eaten. Portions are counted in halves, so that they add up exactly. */
data class FoodEntry(val id: Long, val date: LocalDate, val meal: Meal, val food: Food, val halfPortions: Int) {
    val calories: Int? get() = food.calories?.let { (it * halfPortions + 1) / 2 }
}

/** @property unknown how many entries are missing from [calories]. */
data class CalorieTotal(val calories: Int, val unknown: Int)

fun List<FoodEntry>.calorieTotal() =
    CalorieTotal(calories = sumOf { it.calories ?: 0 }, unknown = count { it.calories == null })
