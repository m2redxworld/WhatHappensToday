package com.m2redx.whtandroid.domain.model

import com.m2redx.whtandroid.domain.nameKey
import java.time.LocalDate

enum class Meal { BREAKFAST, LUNCH, DINNER, SNACK }

/**
 * @property portion what one portion is, such as "1 dilim (30 g)"; null when the user did not say.
 * @property calories kilocalories in one portion, always an estimate; null when unknown.
 * @property macros of one portion, also an estimate; null when unknown.
 */
data class Food(
    val name: String,
    val portion: String? = null,
    val calories: Int? = null,
    val macros: Macros? = null,
)

/** Grams of the nutrients that give energy. */
data class Macros(val carbs: Int, val protein: Int, val fat: Int)

/** Something eaten. Portions are counted in halves, so that they add up exactly. */
data class FoodEntry(val id: Long, val date: LocalDate, val meal: Meal, val food: Food, val halfPortions: Int) {
    val calories: Int? get() = food.calories?.let { (it * halfPortions + 1) / 2 }
}

/** @property unknown how many entries are missing from [calories]. */
data class CalorieTotal(val calories: Int, val unknown: Int)

fun List<FoodEntry>.calorieTotal() =
    CalorieTotal(calories = sumOf { it.calories ?: 0 }, unknown = count { it.calories == null })

/**
 * @property shares how the energy divides, in percent that add up to 100; null when there is nothing to divide.
 * @property unknown how many entries are missing.
 */
data class MacroTotal(val grams: Macros, val shares: Macros?, val unknown: Int)

fun List<FoodEntry>.macroTotal(): MacroTotal {
    val known = mapNotNull { entry -> entry.food.macros?.let { it to entry.halfPortions } }
    fun halves(gramsOf: (Macros) -> Int) = known.sumOf { (macros, halves) -> gramsOf(macros) * halves }
    val carbs = halves { it.carbs }
    val protein = halves { it.protein }
    val fat = halves { it.fat }
    return MacroTotal(
        grams = Macros((carbs + 1) / 2, (protein + 1) / 2, (fat + 1) / 2),
        // Kilocalories in a gram of each.
        shares = percentages(listOf(carbs * 4, protein * 4, fat * 9))?.let { (c, p, f) -> Macros(c, p, f) },
        unknown = size - known.size,
    )
}

/** Rounds down, and gives what is left of the 100 to the parts that lost the most. */
private fun percentages(parts: List<Int>): List<Int>? {
    val sum = parts.sum()
    if (sum == 0) return null
    val left = 100 - parts.sumOf { it * 100 / sum }
    val raised = parts.indices.sortedByDescending { parts[it] * 100 % sum }.take(left)
    return parts.mapIndexed { index, part -> part * 100 / sum + if (index in raised) 1 else 0 }
}

/** What is eaten again and again, most often first, as it was last entered. */
fun List<FoodEntry>.frequentFoods(): List<Food> = groupBy { nameKey(it.food.name) }.values
    // On separate days: two helpings of the same meal are no habit.
    .map { entries -> entries.distinctBy { it.date }.size to entries.maxBy { it.id }.food }
    .filter { (days, _) -> days >= 2 }
    .sortedByDescending { (days, _) -> days }
    .take(MAX_FREQUENT)
    .map { (_, food) -> food }

private const val MAX_FREQUENT = 5
