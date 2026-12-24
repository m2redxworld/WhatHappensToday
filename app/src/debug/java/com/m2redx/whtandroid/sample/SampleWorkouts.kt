package com.m2redx.whtandroid.sample

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.SetValues
import com.m2redx.whtandroid.domain.model.SetValues.Endurance
import com.m2redx.whtandroid.domain.model.SetValues.Strength
import java.time.LocalDate
import java.time.ZoneId

internal class SampleWorkout(val event: Event, val exercises: List<SampleExercise>)

internal class SampleExercise(val name: String, val kind: ExerciseKind, val sets: List<SetValues>)

/** Twelve workouts in the four weeks before [today], for trying out the progress chart. Oldest first. */
internal fun sampleWorkouts(today: LocalDate, zone: ZoneId, now: Long): List<SampleWorkout> {
    fun lift(name: String, kilograms: Double, vararg reps: Int) = SampleExercise(
        name = name,
        kind = ExerciseKind.STRENGTH,
        sets = reps.map { Strength(it, (kilograms * 1000).toInt().takeIf { grams -> grams > 0 }) },
    )

    fun endurance(name: String, minutes: Int, meters: Int?) =
        SampleExercise(name, ExerciseKind.ENDURANCE, listOf(Endurance(minutes * 60, meters)))

    val workouts = listOf(
        28 to listOf(lift("Bench press", 60.0, 10, 10, 8), lift("Barfiks", 0.0, 6, 5, 4)),
        26 to listOf(lift("Squat", 80.0, 10, 8, 8), endurance("Koşu", 20, 3_100)),
        24 to listOf(lift("Deadlift", 90.0, 6, 6, 5), lift("Lat pulldown", 45.0, 12, 10, 10)),
        21 to listOf(lift("Bench press", 62.5, 10, 9, 8), lift("Barfiks", 0.0, 7, 6, 5)),
        19 to listOf(lift("Squat", 82.5, 10, 9, 8, 8), endurance("Koşu", 25, 3_900)),
        17 to listOf(endurance("Bisiklet", 45, 15_000)),
        14 to listOf(lift("Bench press", 65.0, 10, 8, 8, 6), lift("Barfiks", 0.0, 8, 6, 6)),
        12 to listOf(lift("Deadlift", 95.0, 6, 5, 5), lift("Lat pulldown", 50.0, 12, 10, 9)),
        9 to listOf(lift("Squat", 87.5, 8, 8, 8, 6), endurance("Koşu", 28, 4_600)),
        7 to listOf(lift("Bench press", 65.0, 10, 10, 9, 8), lift("Barfiks", 0.0, 9, 7, 6)),
        4 to listOf(lift("Deadlift", 102.5, 5, 5, 5), lift("Lat pulldown", 52.5, 12, 11, 10)),
        2 to listOf(lift("Bench press", 70.0, 8, 8, 7, 6), lift("Squat", 90.0, 8, 8, 6), endurance("Koşu", 32, 5_400)),
    )
    return workouts.map { (daysAgo, exercises) ->
        val start = today.minusDays(daysAgo.toLong()).atTime(19, 0).atZone(zone)
        val event = Event(
            id = "sample-workout-$daysAgo",
            title = "Örnek idman",
            description = null,
            type = EventType.TASK,
            startAt = start.toInstant().toEpochMilli(),
            endAt = start.plusHours(1).toInstant().toEpochMilli(),
            isAllDay = false,
            timezone = zone.id,
            recurrenceRule = null,
            reminderMinutesBefore = null,
            isCompleted = true,
            createdAt = now,
            updatedAt = now,
            category = EventCategory.WORKOUT,
        )
        SampleWorkout(event, exercises)
    }
}
