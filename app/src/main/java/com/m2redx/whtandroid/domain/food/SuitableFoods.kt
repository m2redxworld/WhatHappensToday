package com.m2redx.whtandroid.domain.food

import com.m2redx.whtandroid.domain.model.EatingHabits
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.domain.model.NutritionGoal
import java.time.LocalDate
import kotlin.random.Random

/**
 * A few foods of the fixed list for a [meal] that fit what the user told. Plain rules; different ones every day.
 *
 * @param left of the goal for the day; negative once it has been passed.
 * @return nothing when the user told nothing to go by.
 */
fun suitableFoods(meal: Meal, habits: EatingHabits, left: NutritionGoal, date: LocalDate): List<Food> {
    if (habits == EatingHabits() && left == NutritionGoal()) return emptyList()
    val fitting = FoodCatalog.groups
        .filter { it.title in meal.titles }
        .flatMap { it.foods }
        .filter { habits.conflictWith(it.name) == null }
        .filter { food -> left.calories == null || (food.calories ?: 0) <= left.calories }
    val needsProtein = left.protein != null && left.protein > 0
    val best = if (needsProtein) fitting.filter { it.isRichInProtein }.ifEmpty { fitting } else fitting
    return best.shuffled(Random(date.toEpochDay() * Meal.entries.size + meal.ordinal)).take(MAX_SUITABLE)
}

/** A fifth of its energy. */
private val Food.isRichInProtein: Boolean
    get() = calories != null && macros != null && macros.protein * 4 * 5 >= calories

private val Meal.titles: Set<String>
    get() = when (this) {
        Meal.BREAKFAST -> setOf("Kahvaltılık", "Süt ürünleri")
        Meal.LUNCH, Meal.DINNER -> setOf("Çorba ve ev yemekleri", "Et, tavuk ve balık")
        Meal.SNACK -> setOf("Süt ürünleri", "Meyve ve sebze", "Kuruyemiş ve atıştırmalık")
    }

private const val MAX_SUITABLE = 4
