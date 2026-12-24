package com.m2redx.whtandroid.domain.health

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.SetValues.Endurance
import com.m2redx.whtandroid.domain.model.SetValues.Strength
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeWorkoutRepository
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutReaderTest {

    private val events = FakeEventRepository()
    private val workouts = FakeWorkoutRepository()
    private val reader = WorkoutReader(events, workouts)
    private val zone = ZoneId.of("Europe/Istanbul")
    private val friday = LocalDate.of(2026, 12, 25)

    @Test
    fun `workouts come with the exercises of their own day`() = runTest {
        events.saveEvent(event("daily", EventCategory.WORKOUT).copy(recurrenceRule = "FREQ=DAILY"))
        events.saveEvent(event("once", EventCategory.WORKOUT))
        events.saveEvent(event("other", EventCategory.GENERAL))
        workouts.addExercise(EventDay("daily", friday.plusDays(1)), "Squat", ExerciseKind.STRENGTH)
        workouts.addExercise(EventDay("once", null), "Koşu", ExerciseKind.ENDURANCE)

        val found = reader.observeWorkouts(friday, friday.plusDays(1), zone).first()
            .map { Triple(it.occurrence.event.id, it.occurrence.date, it.exercises.map { e -> e.name }) }

        assertEquals(
            setOf(
                Triple("daily", friday, emptyList()),
                Triple("once", friday, listOf("Koşu")),
                Triple("daily", friday.plusDays(1), listOf("Squat")),
            ),
            found.toSet(),
        )
        assertTrue(reader.observeWorkouts(friday.minusDays(2), friday.minusDays(1), zone).first().isEmpty())
    }

    @Test
    fun `totals leave out sets that were not filled in`() = runTest {
        events.saveEvent(event("a", EventCategory.WORKOUT))
        val day = EventDay("a", null)
        workouts.addExercise(day, "Squat", ExerciseKind.STRENGTH)
        workouts.addExercise(day, "Lunge", ExerciseKind.STRENGTH)
        workouts.addExercise(day, "Koşu", ExerciseKind.ENDURANCE)
        val (squat, lunge, run) = workouts.observeExercises(day).first()
        listOf(Strength(10, 50_000), Strength(8, null), Strength(null, 50_000)).forEach { workouts.addSet(squat.id, it) }
        workouts.setSetCount(lunge.id, 3)
        workouts.addSet(run.id, Endurance(1_800, 5_000))
        workouts.addSet(run.id, Endurance(null, 400))

        val totals = reader.observeWorkouts(friday, friday, zone).first().totals()

        assertEquals(WorkoutTotals(exercises = 2, sets = 2, seconds = 1_800, meters = 5_400), totals)
    }

    private fun event(id: String, category: EventCategory) = Event(
        id = id,
        title = id,
        description = null,
        type = EventType.ROUTINE,
        startAt = friday.atTime(18, 0).atZone(zone).toInstant().toEpochMilli(),
        endAt = null,
        isAllDay = false,
        timezone = zone.id,
        recurrenceRule = null,
        reminderMinutesBefore = null,
        isCompleted = false,
        createdAt = 0,
        updatedAt = 0,
        category = category,
    )
}
