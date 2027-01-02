package com.m2redx.whtandroid.domain.model

import java.time.LocalDate
import kotlin.math.pow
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

/** What to eat in a day to come closer to a [BodyGoal]. */
sealed interface DailyNeed {
    /**
     * Rounded, so that it does not look exact.
     *
     * @property need what keeps the weight as it is.
     * @property aim what [goal] is for; [WeightAim.KEEP] once the target has been reached.
     */
    data class Known(val need: Int, val goal: NutritionGoal, val aim: WeightAim) : DailyNeed

    /** Nothing is known about the body or the activity. */
    data object MissingInfo : DailyNeed

    /** The formula is made for adults. */
    data object AdultsOnly : DailyNeed

    /** Losing weight would end below what is healthy, so there is no number for it. */
    data object Underweight : DailyNeed
}

/** An estimate. Never less than the body uses at rest, nor less than is sensible without a doctor. */
fun BodyInfo.dailyNeed(goal: BodyGoal, today: LocalDate): DailyNeed {
    val basal = when (val basal = basalMetabolism(today)) {
        is BasalMetabolism.Known -> basal.calories
        is BasalMetabolism.MissingInfo -> return DailyNeed.MissingInfo
        BasalMetabolism.AdultsOnly -> return DailyNeed.AdultsOnly
    }
    val activity = goal.activity
    if (activity == null || weightKg == null || heightCm == null) return DailyNeed.MissingInfo

    val target = goal.targetWeightKg
    val aim = when (goal.aim) {
        WeightAim.LOSE -> {
            if (minOf(weightKg, target ?: weightKg) < healthyWeightFrom(heightCm)) return DailyNeed.Underweight
            if (target != null && weightKg <= target) WeightAim.KEEP else WeightAim.LOSE
        }
        WeightAim.GAIN -> if (target != null && weightKg >= target) WeightAim.KEEP else WeightAim.GAIN
        WeightAim.KEEP, null -> WeightAim.KEEP
    }
    val need = basal * activity.factor
    val calories = when (aim) {
        WeightAim.LOSE -> maxOf(need - minOf(need * MAX_DEFICIT_SHARE, MAX_DEFICIT), basal.toDouble())
        WeightAim.KEEP -> need
        WeightAim.GAIN -> need + SURPLUS
    }
    // Keeps muscle while losing weight, and is needed to build it.
    val proteinPerKg = if (aim == WeightAim.KEEP) activity.proteinPerKg else maxOf(activity.proteinPerKg, CHANGING_PROTEIN_PER_KG)
    return DailyNeed.Known(
        need = need.roundedTo(50),
        goal = NutritionGoal(
            calories = calories.roundedTo(50).coerceIn(SensibleCalories),
            protein = (weightKg * proteinPerKg).roundedTo(5).coerceIn(SensibleProtein),
        ),
        aim = aim,
    )
}

/** The lower end of the usual range, a body mass index of 18.5. */
private fun healthyWeightFrom(heightCm: Int): Double = 18.5 * (heightCm / 100.0).pow(2)

private fun Double.roundedTo(step: Int) = (this / step).roundToInt() * step

/** Less than this is not something to aim for without a doctor. */
val SensibleCalories = 1_200..6_000
val SensibleProtein = 20..300

private const val MAX_DEFICIT_SHARE = 0.2
private const val MAX_DEFICIT = 500.0
private const val SURPLUS = 300
private const val CHANGING_PROTEIN_PER_KG = 1.2
