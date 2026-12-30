package com.m2redx.whtandroid.presentation.workout

import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.SetValues
import com.m2redx.whtandroid.domain.workout.RestTimer
import com.m2redx.whtandroid.presentation.navigation.WorkoutRoute
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeRestAlarm
import com.m2redx.whtandroid.testing.FakeSettingsRepository
import com.m2redx.whtandroid.testing.FakeWorkoutRepository
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutViewModelTest {

    private val repository = FakeWorkoutRepository()
    private val now = Instant.parse("2026-12-25T12:00:00Z")
    private val restAlarm = FakeRestAlarm()
    private val timer = RestTimer(restAlarm, Clock.fixed(now, ZoneOffset.UTC))
    private val friday = LocalDate.of(2026, 12, 25)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `exercises and sets are kept for the day that was opened`() = runTest {
        val viewModel = viewModel(friday)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }
        fun exercises() = viewModel.uiState.value!!.exercises

        viewModel.addExercise("  ", ExerciseKind.STRENGTH)
        viewModel.addExercise(" itiş ", ExerciseKind.STRENGTH)
        assertEquals(listOf("İtiş"), repository.workouts.value[EventDay("a", friday)]?.map { it.name })
        assertEquals(listOf("İtiş"), viewModel.uiState.value!!.usedExercises[ExerciseKind.STRENGTH])

        viewModel.setSetCount(exercises().single(), 3)
        val (first, second) = exercises().single().sets
        viewModel.onInputChange(first.id, SetInput(reps = "10", kilograms = "100"))
        viewModel.onInputChange(second.id, SetInput(reps = "8", kilograms = "90"))
        viewModel.copyFirstSetToEmptyOnes(exercises().single())
        val expected = listOf(10 to 100_000, 8 to 90_000, 10 to 100_000).map { (reps, kg) -> SetValues.Strength(reps, kg) }
        assertEquals(expected, exercises().single().sets.map { it.values })

        // Not a number, so the last good value stays saved while the text stays on screen.
        viewModel.onInputChange(first.id, SetInput(reps = "1x"))
        assertEquals(expected, exercises().single().sets.map { it.values })
        assertEquals("1x", viewModel.inputs[first.id]?.reps)

        var isSaved = false
        viewModel.finish { isSaved = true }
        assertTrue(isSaved)

        viewModel.removeExercise(exercises().single())
        assertTrue(exercises().isEmpty())
    }

    @Test
    fun `a saved workout is added to another day, and filled in like the last time`() = runTest {
        val viewModel = viewModel(friday)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }
        viewModel.addExercise("Bench press", ExerciseKind.STRENGTH)
        viewModel.setSetCount(viewModel.uiState.value!!.exercises.single(), 3)
        viewModel.saveTemplate(" ")
        viewModel.saveTemplate(" Göğüs günü ")
        assertEquals(listOf("Göğüs günü"), viewModel.uiState.value!!.templates.map { it.name })

        val next = friday.plusDays(7)
        val other = viewModel(next)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { other.uiState.collect { } }
        other.addFromTemplate(other.uiState.value!!.templates.single())
        val exercise = other.uiState.value!!.exercises.single()
        assertEquals("Bench press" to 3, exercise.name to exercise.sets.size)

        val lastTime = listOf(SetValues.Strength(10, 60_000), SetValues.Strength(8, 65_000))
        other.fillLikeLastTime(exercise.copy(previousSets = lastTime))
        assertEquals(
            lastTime + SetValues.Strength(null, null),
            other.uiState.value!!.exercises.single().sets.map { it.values },
        )
    }

    @Test
    fun `a rest is as long as it was last chosen`() = runTest {
        val viewModel = viewModel(friday)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.rest.collect { } }

        viewModel.setRestSeconds(120)
        viewModel.startRest()
        assertEquals(RestUiState(120, now.plusSeconds(120)), viewModel.rest.value)
        viewModel.extendRest()
        assertEquals(now.plusSeconds(135), restAlarm.at)
        viewModel.stopRest()
        assertEquals(null, viewModel.rest.value?.endsAt)
    }

    private fun viewModel(date: LocalDate) = WorkoutViewModel(
        WorkoutRoute("a", date.toEpochDay()), FakeEventRepository(), repository, FakeSettingsRepository(), timer,
    )
}
