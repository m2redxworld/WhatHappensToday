package com.m2redx.whtandroid.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.m2redx.whtandroid.data.local.WhtDatabase
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.ExerciseKind.ENDURANCE
import com.m2redx.whtandroid.domain.model.ExerciseKind.STRENGTH
import com.m2redx.whtandroid.domain.model.SetValues
import com.m2redx.whtandroid.domain.recurrence.OccurrenceCalculator
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OfflineWorkoutRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, WhtDatabase::class.java).build()
    private val events = OfflineEventRepository(database.eventDao(), OccurrenceCalculator(), Clock.systemUTC())
    private val repository = OfflineWorkoutRepository(database.workoutDao())
    private val monday = LocalDate.of(2026, 12, 21)
    private val today = EventDay("a", monday)
    private val heavy = SetValues.Strength(8, 102_500)
    private val light = SetValues.Strength(12, null)

    @Before
    fun saveEvents() = runBlocking {
        events.saveEvent(event("a").copy(recurrenceRule = "FREQ=DAILY"))
        events.saveEvent(event("b"))
    }

    @After
    fun closeDatabase() = database.close()

    @Test
    fun setsAreReadBackInOrderAndCanBeChanged() = runTest {
        val run = SetValues.Endurance(1_800, 5_000)
        repository.addExercise(today, "Bench press", STRENGTH)
        repository.addExercise(today, "BENCH PRESS", STRENGTH)
        repository.addExercise(today, "Koşu", ENDURANCE)
        val (bench, running) = exercises(today)
        repository.addSet(bench.id, heavy)
        repository.addSet(running.id, run)
        repository.addSet(bench.id, light)
        assertEquals(listOf(listOf(heavy, light), listOf(run)), exercises(today).map { e -> e.sets.map { it.values } })

        val first = exercises(today).first().sets.first()
        repository.updateSet(first.id, light)
        repository.removeExercise(running.id)
        assertEquals(listOf(light, light), exercises(today).single().sets.map { it.values })
        repository.removeSet(first.id)
        assertEquals(1, exercises(today).single().sets.size)
        assertEquals(mapOf(today to 1), repository.observeExerciseCounts().first())
    }

    @Test
    fun setCountAddsEmptySetsAndRemovesFromTheEnd() = runTest {
        val empty = SetValues.Strength(null, null)
        repository.addExercise(today, "Squat", STRENGTH)
        val id = exercises(today).single().id
        suspend fun values() = exercises(today).single().sets.map { it.values }

        repository.setSetCount(id, 3)
        repository.updateSet(exercises(today).single().sets.first().id, heavy)
        assertEquals(listOf(heavy, empty, empty), values())
        repository.setSetCount(id, 2)
        assertEquals(listOf(heavy, empty), values())

        val tomorrow = EventDay("a", monday.plusDays(1))
        repository.addExercise(tomorrow, "Squat", STRENGTH)
        assertEquals(listOf(heavy), exercises(tomorrow).single().previousSets)
    }

    @Test
    fun previousSetsComeFromTheLastTimeInAnyEvent() = runTest {
        suspend fun log(day: EventDay, name: String, vararg sets: SetValues) {
            repository.addExercise(day, name, STRENGTH)
            sets.forEach { repository.addSet(exercises(day).last().id, it) }
        }
        log(today, "Squat", light)
        log(EventDay("b", null), "SQUAT", heavy, light)
        // Added but never done, so it does not count.
        log(EventDay("a", monday.plusDays(1)), "Squat", SetValues.Strength(null, null))
        val latest = EventDay("a", monday.plusDays(2))
        log(latest, "Squat", light)

        assertEquals(listOf(heavy, light), exercises(latest).single().previousSets)
        assertTrue(exercises(today).single().previousSets.isEmpty())
        assertEquals(1, repository.observeUsedExercises(STRENGTH).first().size)
    }

    @Test
    fun workoutFollowsWhenTheEventStartsRepeatingAndGoesWithTheEvent() = runTest {
        repository.addExercise(EventDay("b", null), "Squat", STRENGTH)

        events.saveEvent(event("b").copy(recurrenceRule = "FREQ=DAILY"))
        assertEquals(listOf("Squat"), exercises(EventDay("b", monday)).map { it.name })

        events.deleteEvent("b")
        assertTrue(repository.observeExerciseCounts().first().isEmpty())
    }

    @Test
    fun aTemplateKeepsTheExercisesButNotWhatWasLifted() = runTest {
        repository.addExercise(today, "Squat", STRENGTH)
        repository.addExercise(today, "Koşu", ENDURANCE)
        repository.setSetCount(exercises(today).first().id, 3)
        repository.updateSet(exercises(today).first().sets.first().id, heavy)
        repository.saveTemplate("Bacak günü", exercises(today).take(1))
        repository.saveTemplate("Bacak günü", exercises(today))
        val template = repository.observeTemplates().first().single()
        assertEquals(listOf("Squat", "Koşu"), template.exercises)

        val next = EventDay("a", monday.plusDays(7))
        repository.addExercise(next, "Koşu", ENDURANCE)
        repeat(2) { repository.addFromTemplate(next, template.id) }

        val added = exercises(next)
        assertEquals(setOf("Koşu", "Squat"), added.map { it.name }.toSet())
        assertEquals(2, added.size)
        val squat = added.single { it.name == "Squat" }
        assertEquals(3, squat.sets.size)
        assertTrue(squat.sets.all { it.isEmpty })
        assertEquals(listOf(heavy), squat.previousSets)

        repository.removeTemplate(template.id)
        assertTrue(repository.observeTemplates().first().isEmpty())
        assertEquals(2, exercises(next).size)
    }

    private suspend fun exercises(day: EventDay) = repository.observeExercises(day).first()

    private fun event(id: String) = Event(
        id = id,
        title = "Spor",
        description = null,
        type = EventType.ROUTINE,
        startAt = monday.atTime(10, 0).atZone(ZoneId.of("Europe/Istanbul")).toInstant().toEpochMilli(),
        endAt = null,
        isAllDay = false,
        timezone = "Europe/Istanbul",
        recurrenceRule = null,
        reminderMinutesBefore = null,
        isCompleted = false,
        createdAt = 0,
        updatedAt = 0,
        category = EventCategory.WORKOUT,
    )
}
