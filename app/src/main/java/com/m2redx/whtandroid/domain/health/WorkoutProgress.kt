package com.m2redx.whtandroid.domain.health

import com.m2redx.whtandroid.domain.model.Exercise
import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.SetValues
import com.m2redx.whtandroid.domain.workout.exerciseKey
import java.time.LocalDate

/** What is compared between days, and the unit it is counted in. */
enum class ProgressMeasure {
    SETS,

    /** Weight times repetitions of all sets, in kilograms. */
    LIFTED_KILOGRAMS,
    MINUTES,

    /** The heaviest set, in kilograms. */
    TOP_KILOGRAMS,

    /** The most repetitions in one set. */
    TOP_REPS,
}

data class ProgressPoint(val date: LocalDate, val value: Double)

/** An exercise that can be followed over time. */
data class ProgressExercise(val name: String, val kind: ExerciseKind)

/** @property points one for each day that has a value, oldest first. */
data class Progress(val measure: ProgressMeasure, val points: List<ProgressPoint>)

/** The totals of each day. Only the measures that have something to show. */
fun List<DayWorkout>.dailyProgress(): List<Progress> = listOf(
    progress(ProgressMeasure.SETS) { sets -> sets.count { it is SetValues.Strength }.toDouble() },
    progress(ProgressMeasure.LIFTED_KILOGRAMS) { sets -> sets.sumOf { it.liftedKilograms } },
    progress(ProgressMeasure.MINUTES) { sets -> sets.sumOf { it.minutes } },
).filter { it.points.isNotEmpty() }

/** Everything that was done at least once, the most frequent first. */
fun List<DayWorkout>.progressExercises(): List<ProgressExercise> = flatMap { it.exercises }
    .filter { it.doneSets.isNotEmpty() }
    .groupBy { exerciseKey(it.name) to it.kind }
    .values
    .sortedByDescending { it.size }
    .map { ProgressExercise(it.last().name, it.last().kind) }

/** The best set of each day by weight, or by repetitions if no weight is used; minutes for other sports. */
fun List<DayWorkout>.progressOf(exercise: ProgressExercise): Progress {
    val isWanted = { other: Exercise ->
        other.kind == exercise.kind && exerciseKey(other.name) == exerciseKey(exercise.name)
    }
    if (exercise.kind == ExerciseKind.ENDURANCE) {
        return progress(ProgressMeasure.MINUTES, isWanted) { sets -> sets.sumOf { it.minutes } }
    }
    val byWeight = progress(ProgressMeasure.TOP_KILOGRAMS, isWanted) { sets -> sets.maxOf { it.kilograms } }
    if (byWeight.points.isNotEmpty()) return byWeight
    return progress(ProgressMeasure.TOP_REPS, isWanted) { sets ->
        sets.maxOf { (it as? SetValues.Strength)?.reps ?: 0 }.toDouble()
    }
}

private fun List<DayWorkout>.progress(
    measure: ProgressMeasure,
    isWanted: (Exercise) -> Boolean = { true },
    valueOf: (List<SetValues>) -> Double,
) = Progress(
    measure = measure,
    points = groupBy({ it.occurrence.date }, { it.exercises })
        .mapValues { (_, exercises) -> exercises.flatten().filter(isWanted).flatMap { it.doneSets } }
        .filterValues { it.isNotEmpty() }
        .map { (date, sets) -> ProgressPoint(date, valueOf(sets)) }
        .filter { it.value > 0 }
        .sortedBy { it.date },
)

private val SetValues.kilograms: Double
    get() = ((this as? SetValues.Strength)?.weightGrams ?: 0) / 1000.0

private val SetValues.liftedKilograms: Double
    get() = ((this as? SetValues.Strength)?.reps ?: 0) * kilograms

private val SetValues.minutes: Double
    get() = ((this as? SetValues.Endurance)?.seconds ?: 0) / 60.0
