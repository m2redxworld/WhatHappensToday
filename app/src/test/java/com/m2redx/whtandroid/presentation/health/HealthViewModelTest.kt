package com.m2redx.whtandroid.presentation.health

import com.m2redx.whtandroid.domain.health.WorkoutReader
import com.m2redx.whtandroid.domain.model.StepsAccess
import com.m2redx.whtandroid.presentation.steps.StepsUiState
import com.m2redx.whtandroid.testing.FakeCurrentTime
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeStepRepository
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HealthViewModelTest {

    private val today = LocalDate.of(2026, 12, 24)
    private val time = FakeCurrentTime(today.atTime(23, 59).atZone(ZoneId.of("Europe/Istanbul")))

    private val steps = FakeStepRepository()

    private fun createViewModel() =
        HealthViewModel(WorkoutReader(FakeEventRepository(), FakeWorkoutRepository()), steps, time)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `follows today until another day is picked`() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }
        fun state() = viewModel.uiState.value!!
        assertEquals(today, state().selectedDate)

        time.minutes.value = time.minutes.value.plusMinutes(1)
        assertEquals(today.plusDays(1), state().selectedDate)

        viewModel.selectDate(today.minusDays(5))
        time.minutes.value = time.minutes.value.plusDays(1)
        assertEquals(today.minusDays(5), state().selectedDate)
        assertNotNull(state().workouts[today.minusDays(6)])
        assertNull(state().workouts[today])

        viewModel.selectDate(state().today)
        time.minutes.value = time.minutes.value.plusDays(1)
        assertEquals(today.plusDays(3), state().selectedDate)
    }

    @Test
    fun `steps are read once they are allowed and again every minute`() = runTest {
        steps.access = StepsAccess.NOT_ALLOWED
        steps.steps = mapOf(today to 4_000L, today.minusDays(29) to 1_000L, today.minusDays(30) to 9L)
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.steps.collect { } }
        assertEquals(StepsUiState(StepsAccess.NOT_ALLOWED), viewModel.steps.value)

        viewModel.onStepsAnswer(isAllowed = false)
        assertTrue(viewModel.steps.value!!.wasRefused)

        steps.access = StepsAccess.ALLOWED
        viewModel.refreshSteps()
        assertEquals(steps.steps - today.minusDays(30), viewModel.steps.value!!.byDate)

        steps.steps = mapOf(today.plusDays(1) to 12L)
        time.minutes.value = time.minutes.value.plusMinutes(1)
        assertEquals(steps.steps, viewModel.steps.value!!.byDate)

        steps.fails = true
        viewModel.refreshSteps()
        assertTrue(viewModel.steps.value!!.hasFailed)
    }
}
