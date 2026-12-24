package com.m2redx.whtandroid.domain.health

import com.m2redx.whtandroid.domain.health.ProgressMeasure.LIFTED_KILOGRAMS
import com.m2redx.whtandroid.domain.health.ProgressMeasure.MINUTES
import com.m2redx.whtandroid.domain.health.ProgressMeasure.SETS
import com.m2redx.whtandroid.domain.health.ProgressMeasure.TOP_KILOGRAMS
import com.m2redx.whtandroid.domain.health.ProgressMeasure.TOP_REPS
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.ExerciseKind.ENDURANCE
import com.m2redx.whtandroid.domain.model.ExerciseKind.STRENGTH
import com.m2redx.whtandroid.domain.model.SetValues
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

class WorkoutProgressTest {

    private val events = FakeEventRepository()
    private val workouts = FakeWorkoutRepository()
    private val zone = ZoneId.of("Europe/Istanbul")
    private val monday = LocalDate.of(2026, 12, 21)
    private val tuesday = monday.plusDays(1)

    @Test
    fun `adds up all workouts of a day`() = runTest {
        log("a", monday, "Squat", Strength(10, 50_000), Strength(8, 52_500), Strength(null, 90_000))
        log("b", monday, "Koşu", Endurance(1_800, null))
        log("c", tuesday, "Barfiks", Strength(6, null))
        log("d", tuesday, "Yüzme", Endurance(null, 800))

        val expected = listOf(
            Progress(SETS, listOf(ProgressPoint(monday, 2.0), ProgressPoint(tuesday, 1.0))),
            Progress(LIFTED_KILOGRAMS, listOf(ProgressPoint(monday, 920.0))),
            Progress(MINUTES, listOf(ProgressPoint(monday, 30.0))),
        )
        assertEquals(expected, history().dailyProgress())
        assertTrue(emptyList<DayWorkout>().dailyProgress().isEmpty())
    }

    @Test
    fun `follows one exercise by its best set`() = runTest {
        log("a", monday, "Squat", Strength(10, 50_000), Strength(8, 52_500))
        log("b", tuesday, "SQUAT", Strength(5, 60_000), Strength(null, null))
        log("c", tuesday, "Barfiks", Strength(6, null), Strength(9, null))
        log("d", monday, "Lunge", Strength(null, null))
        val history = history()

        val (squat, pullUp) = history.progressExercises().also { assertEquals(2, it.size) }

        assertEquals(
            Progress(TOP_KILOGRAMS, listOf(ProgressPoint(monday, 52.5), ProgressPoint(tuesday, 60.0))),
            history.progressOf(squat),
        )
        assertEquals(Progress(TOP_REPS, listOf(ProgressPoint(tuesday, 9.0))), history.progressOf(pullUp))
    }

    private suspend fun history() = WorkoutReader(events, workouts).observeWorkouts(monday, tuesday, zone).first()

    private suspend fun log(id: String, date: LocalDate, exercise: String, vararg sets: SetValues) {
        events.saveEvent(event(id, date))
        val day = EventDay(id, null)
        workouts.addExercise(day, exercise, if (sets.first() is Strength) STRENGTH else ENDURANCE)
        val added = workouts.observeExercises(day).first().single()
        sets.forEach { workouts.addSet(added.id, it) }
    }

    private fun event(id: String, date: LocalDate) = Event(
        id = id,
        title = id,
        description = null,
        type = EventType.TASK,
        startAt = date.atTime(18, 0).atZone(zone).toInstant().toEpochMilli(),
        endAt = null,
        isAllDay = false,
        timezone = zone.id,
        recurrenceRule = null,
        reminderMinutesBefore = null,
        isCompleted = false,
        createdAt = 0,
        updatedAt = 0,
        category = EventCategory.WORKOUT,
    )
}
