package com.m2redx.whtandroid.domain.health

import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.FoodEntry
import com.m2redx.whtandroid.domain.model.WeightEntry
import com.m2redx.whtandroid.domain.model.calorieTotal
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.FoodRepository
import com.m2redx.whtandroid.domain.repository.WeightRepository
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * What was done in a number of days. Averages only count the days that have a record, and are null without any.
 *
 * @property weight the last one of these days.
 */
data class PeriodTotals(
    val completedPlans: Int,
    val plans: Int,
    val workouts: Int,
    val sets: Int,
    val averageSteps: Int?,
    val averageCalories: Int?,
    val weight: Double?,
)

/**
 * @property to the last day that counts: the end of the week, or today while it is going on.
 * @property previous the same days of the week before, so that both are equally long.
 */
data class WeekSummary(val from: LocalDate, val to: LocalDate, val current: PeriodTotals, val previous: PeriodTotals)

class WeekReader @Inject constructor(
    private val eventRepository: EventRepository,
    private val workoutReader: WorkoutReader,
    private val foodRepository: FoodRepository,
    private val weightRepository: WeightRepository,
) {
    /** @param steps by day; days without any are missing. Must reach back to a week before [monday]. */
    fun observeWeek(
        monday: LocalDate,
        today: LocalDate,
        zone: ZoneId,
        steps: Flow<Map<LocalDate, Long>>,
    ): Flow<WeekSummary> {
        val to = minOf(monday.plusDays(6), today)
        val days = ChronoUnit.DAYS.between(monday, to)
        val previousMonday = monday.minusWeeks(1)
        return combine(
            eventRepository.observeOccurrences(previousMonday, to, zone),
            workoutReader.observeWorkouts(previousMonday, to, zone),
            foodRepository.observeEntries(previousMonday, to),
            weightRepository.observeWeights(),
            steps,
        ) { occurrences, workouts, food, weights, stepsByDay ->
            val totalsOf = { range: ClosedRange<LocalDate> ->
                totals(range, occurrences, workouts, food, weights, stepsByDay)
            }
            WeekSummary(monday, to, totalsOf(monday..to), totalsOf(previousMonday..previousMonday.plusDays(days)))
        }
    }

    private fun totals(
        range: ClosedRange<LocalDate>,
        occurrences: List<EventOccurrence>,
        workouts: List<DayWorkout>,
        food: List<FoodEntry>,
        weights: List<WeightEntry>,
        steps: Map<LocalDate, Long>,
    ): PeriodTotals {
        val plans = occurrences.filter { it.date in range && it.event.type.isCompletable }
        val done = workouts.filter { workout ->
            workout.occurrence.date in range &&
                (workout.occurrence.isCompleted || workout.exercises.any { it.doneSets.isNotEmpty() })
        }
        return PeriodTotals(
            completedPlans = plans.count { it.isCompleted },
            plans = plans.size,
            workouts = done.size,
            sets = done.totals().sets,
            averageSteps = steps.filterKeys { it in range }.values.averageOrNull(),
            averageCalories = food.filter { it.date in range }.groupBy { it.date }.values
                .map { it.calorieTotal().calories.toLong() }.filter { it > 0 }.averageOrNull(),
            weight = weights.lastOrNull { it.date in range }?.kilograms,
        )
    }

    private fun Collection<Long>.averageOrNull(): Int? = if (isEmpty()) null else average().roundToInt()
}
