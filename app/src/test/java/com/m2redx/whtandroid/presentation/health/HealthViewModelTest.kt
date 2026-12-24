package com.m2redx.whtandroid.presentation.health

import com.m2redx.whtandroid.domain.health.WorkoutReader
import com.m2redx.whtandroid.testing.FakeCurrentTime
import com.m2redx.whtandroid.testing.FakeEventRepository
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HealthViewModelTest {

    private val today = LocalDate.of(2026, 12, 24)
    private val time = FakeCurrentTime(today.atTime(23, 59).atZone(ZoneId.of("Europe/Istanbul")))

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `follows today until another day is picked`() = runTest {
        val viewModel = HealthViewModel(WorkoutReader(FakeEventRepository(), FakeWorkoutRepository()), time)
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
}
