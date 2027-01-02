package com.m2redx.whtandroid.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class NutritionTest {

    private val day = LocalDate.of(2026, 12, 24)

    /** Uses 1,880 kcal at rest. */
    private val man = BodyInfo(Gender.MALE, LocalDate.of(1986, 12, 24), 180, 95.0)

    @Test
    fun `an estimate is rounded and follows the activity`() {
        fun need(activity: Activity) = man.dailyNeed(BodyGoal(activity), day)

        assertEquals(DailyNeed.Known(2_250, NutritionGoal(2_250, 75), WeightAim.KEEP), need(Activity.LOW))
        assertEquals(DailyNeed.Known(3_300, NutritionGoal(3_300, 150), WeightAim.KEEP), need(Activity.HIGH))
    }

    @Test
    fun `losing and gaining weight stay within careful limits`() {
        fun goal(activity: Activity, aim: WeightAim, target: Double? = null, body: BodyInfo = man) =
            (body.dailyNeed(BodyGoal(activity, aim, target), day) as DailyNeed.Known).let { it.aim to it.goal.calories }

        assertEquals(WeightAim.LOSE to 2_300, goal(Activity.MEDIUM, WeightAim.LOSE))
        // A fifth less would be below what the body uses at rest.
        assertEquals(WeightAim.LOSE to 1_900, goal(Activity.LOW, WeightAim.LOSE, 80.0))
        assertEquals(WeightAim.GAIN to 3_100, goal(Activity.MEDIUM, WeightAim.GAIN, 100.0))
        // Already there.
        assertEquals(WeightAim.KEEP to 2_800, goal(Activity.MEDIUM, WeightAim.LOSE, 95.0))
        assertEquals(WeightAim.KEEP to 2_800, goal(Activity.MEDIUM, WeightAim.GAIN, 90.0))
        // Small and old, and still not less than is sensible without a doctor.
        val small = BodyInfo(Gender.FEMALE, LocalDate.of(1940, 1, 1), 145, 42.0)
        assertEquals(1_200, goal(Activity.LOW, WeightAim.LOSE, body = small).second)
    }

    @Test
    fun `there is no number for what is unhealthy or unknown`() {
        val lose = BodyGoal(Activity.LOW, WeightAim.LOSE, targetWeightKg = 55.0)
        assertEquals(DailyNeed.Underweight, man.dailyNeed(lose, day))
        assertEquals(DailyNeed.Underweight, man.copy(weightKg = 59.0).dailyNeed(lose.copy(targetWeightKg = null), day))
        assertEquals(DailyNeed.AdultsOnly, man.copy(birthDate = day.minusYears(17)).dailyNeed(lose, day))
        assertEquals(DailyNeed.MissingInfo, man.copy(heightCm = null).dailyNeed(lose, day))
        assertEquals(DailyNeed.MissingInfo, man.dailyNeed(BodyGoal(aim = WeightAim.KEEP), day))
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
