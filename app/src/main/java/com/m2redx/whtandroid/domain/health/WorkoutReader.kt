package com.m2redx.whtandroid.domain.health

import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.Exercise
import com.m2redx.whtandroid.domain.model.SetValues
import com.m2redx.whtandroid.domain.model.dayFor
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.WorkoutRepository
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** A workout on one day, with what was written down for it. */
data class DayWorkout(val occurrence: EventOccurrence, val exercises: List<Exercise>)

/** Sets that were chosen but not filled in do not count. */
data class WorkoutTotals(val exercises: Int, val sets: Int, val seconds: Int, val meters: Int)

fun List<DayWorkout>.totals(): WorkoutTotals {
    val done = flatMap { it.exercises }.map { it.doneSets }.filter { it.isNotEmpty() }
    val endurance = done.flatten().filterIsInstance<SetValues.Endurance>()
    return WorkoutTotals(
        exercises = done.size,
        sets = done.flatten().count { it is SetValues.Strength },
        seconds = endurance.sumOf { it.seconds ?: 0 },
        meters = endurance.sumOf { it.meters ?: 0 },
    )
}

/** Brings the workouts on the plan together with their exercises. */
class WorkoutReader @Inject constructor(
    private val eventRepository: EventRepository,
    private val workoutRepository: WorkoutRepository,
) {
    /** Same range and order as [EventRepository.observeOccurrences]. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeWorkouts(from: LocalDate, to: LocalDate, displayZone: ZoneId): Flow<List<DayWorkout>> =
        eventRepository.observeOccurrences(from, to, displayZone).flatMapLatest { occurrences ->
            val workouts = occurrences.filter { it.event.category == EventCategory.WORKOUT }.map { occurrence ->
                workoutRepository.observeExercises(occurrence.event.dayFor(occurrence.scheduledDate))
                    .map { DayWorkout(occurrence, it) }
            }
            if (workouts.isEmpty()) flowOf(emptyList()) else combine(workouts) { it.toList() }
        }
}
