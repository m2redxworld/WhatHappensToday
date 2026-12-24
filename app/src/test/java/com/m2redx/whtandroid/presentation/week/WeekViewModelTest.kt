package com.m2redx.whtandroid.presentation.week

import com.m2redx.whtandroid.domain.health.PeriodTotals
import com.m2redx.whtandroid.domain.health.WeekReader
import com.m2redx.whtandroid.domain.health.WorkoutReader
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.testing.FakeCurrentTime
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeFoodRepository
import com.m2redx.whtandroid.testing.FakeStepRepository
import com.m2redx.whtandroid.testing.FakeWeightRepository
import com.m2redx.whtandroid.testing.FakeWorkoutRepository
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeekViewModelTest {

    private val zone = ZoneId.of("Europe/Istanbul")

    /** A Wednesday. */
    private val today = LocalDate.of(2026, 12, 23)
    private val monday = LocalDate.of(2026, 12, 21)
    private val events = FakeEventRepository()
    private val food = FakeFoodRepository()
    private val steps = FakeStepRepository()
    private val weights = FakeWeightRepository()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun addTask(date: LocalDate, isCompleted: Boolean, type: EventType = EventType.TASK) {
        val start = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val id = "$date-${events.events.value.size}"
        events.saveEvent(Event(id, "Plan", null, type, start, null, false, zone.id, null, null, isCompleted, 1, 1))
    }

    @Test
    fun `compares the same days of both weeks`() = runTest {
        addTask(monday, isCompleted = true)
        addTask(today, isCompleted = false)
        addTask(today, isCompleted = false, type = EventType.EVENT)
        addTask(monday.minusDays(7), isCompleted = true)
        // Thursday last week, which this week has not reached.
        addTask(monday.minusDays(4), isCompleted = true)
        food.addEntry(monday, Meal.LUNCH, Food("Pilav", calories = 300), halfPortions = 2)
        food.addEntry(today, Meal.LUNCH, Food("Pilav", calories = 300), halfPortions = 4)
        steps.steps = mapOf(monday to 4_000L, today to 5_001L, monday.minusDays(7) to 9_000L)
        weights.setWeight(monday.minusDays(6), 71.0)
        weights.setWeight(monday, 70.5)

        val reader = WeekReader(events, WorkoutReader(events, FakeWorkoutRepository()), food, weights)
        val viewModel = WeekViewModel(reader, steps, FakeCurrentTime(today.atTime(12, 0).atZone(zone)))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }

        val state = viewModel.uiState.value!!
        assertEquals(monday to today, state.summary.from to state.summary.to)
        assertEquals(PeriodTotals(1, 2, 0, 0, 4_501, 450, 70.5), state.summary.current)
        assertEquals(PeriodTotals(1, 1, 0, 0, 9_000, null, 71.0), state.summary.previous)
        assertTrue(state.isCurrent)

        viewModel.showPrevious()
        val earlier = viewModel.uiState.value!!
        assertFalse(earlier.isCurrent)
        assertEquals(monday.minusDays(1), earlier.summary.to)
        assertEquals(2, earlier.summary.current.completedPlans)

        viewModel.showNext()
        viewModel.showNext()
        assertEquals(state, viewModel.uiState.value)
    }

    @Test
    fun `steps that cannot be read leave the rest in place`() = runTest {
        addTask(monday, isCompleted = true)
        steps.fails = true
        val reader = WeekReader(events, WorkoutReader(events, FakeWorkoutRepository()), food, weights)
        val viewModel = WeekViewModel(reader, steps, FakeCurrentTime(today.atTime(12, 0).atZone(zone)))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }

        assertNull(viewModel.uiState.value!!.summary.current.averageSteps)
        assertEquals(1, viewModel.uiState.value!!.summary.current.completedPlans)
    }
}
