package com.m2redx.whtandroid.presentation.health

import com.m2redx.whtandroid.domain.health.WorkoutReader
import com.m2redx.whtandroid.domain.model.BasalMetabolism
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.BodyPart
import com.m2redx.whtandroid.domain.model.Gender
import com.m2redx.whtandroid.domain.model.StepsAccess
import com.m2redx.whtandroid.presentation.steps.StepsUiState
import com.m2redx.whtandroid.testing.FakeCurrentTime
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeProfileRepository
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
    private val profile = FakeProfileRepository()
    private val weights = FakeWeightRepository()

    private fun createViewModel() =
        HealthViewModel(WorkoutReader(FakeEventRepository(), FakeWorkoutRepository()), steps, profile, weights, time)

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
    fun `weights can be entered, changed and removed`() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.weights.collect { } }

        viewModel.setWeight(today, 71.0)
        viewModel.setWeight(today.minusDays(7), 72.0)
        viewModel.setWeight(today, 70.5)
        assertEquals(listOf(72.0, 70.5), viewModel.weights.value?.map { it.kilograms })

        viewModel.setWeight(today, null)
        assertEquals(listOf(72.0), viewModel.weights.value?.map { it.kilograms })

        weights.fails = true
        viewModel.setWeight(today, 70.0)
        assertEquals(true, viewModel.hasWeightFailed.value)
    }

    @Test
    fun `basal metabolism follows the body`() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.basal.collect { } }
        assertEquals(BasalMetabolism.MissingInfo(BodyPart.entries), viewModel.basal.value)

        profile.setBody(BodyInfo(Gender.MALE, LocalDate.of(1996, 12, 24), 180, 80.0))
        assertEquals(BasalMetabolism.Known(1780), viewModel.basal.value)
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
