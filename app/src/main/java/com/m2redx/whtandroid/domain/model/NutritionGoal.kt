package com.m2redx.whtandroid.domain.model

import kotlin.math.roundToInt

/** What the user wants to eat in a day. Null for what they do not keep an eye on. */
data class NutritionGoal(val calories: Int? = null, val protein: Int? = null)

/**
 * @property factor how much energy is used in a day, compared to being at rest.
 * @property proteinPerKg usual grams for each kilogram of body weight.
 */
enum class Activity(val factor: Double, val proteinPerKg: Double) {
    LOW(1.2, 0.8),
    MEDIUM(1.5, 1.2),
    HIGH(1.75, 1.6),
}

/** An estimate of what keeps the weight as it is, rounded so that it does not look exact. */
fun estimateGoal(basal: BasalMetabolism.Known, weightKg: Double, activity: Activity) = NutritionGoal(
    calories = (basal.calories * activity.factor / 50).roundToInt() * 50,
    protein = (weightKg * activity.proteinPerKg / 5).roundToInt() * 5,
)
