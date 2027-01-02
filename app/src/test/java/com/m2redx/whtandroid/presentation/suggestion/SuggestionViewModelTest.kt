package com.m2redx.whtandroid.presentation.suggestion

import com.m2redx.whtandroid.domain.model.DayRhythm
import com.m2redx.whtandroid.testing.FakeCurrentTime
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakePetRepository
import com.m2redx.whtandroid.testing.FakeProfileRepository
import com.m2redx.whtandroid.testing.FakeStepRepository
import com.m2redx.whtandroid.testing.FakeSuggestionRepository
import com.m2redx.whtandroid.testing.FakeWeightRepository
import java.time.LocalDate
import java.time.LocalTime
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SuggestionViewModelTest {

    private val now = LocalDate.of(2026, 12, 24).atTime(12, 0).atZone(ZoneId.of("Europe/Istanbul"))
    private val events = FakeEventRepository()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `only what is accepted is planned`() = runTest {
        val steps = FakeStepRepository().apply { fails = true }
        val viewModel = SuggestionViewModel(
            FakeSuggestionRepository(), events, steps, FakePetRepository(events), FakeWeightRepository(),
            FakeProfileRepository(), FakeCurrentTime(now),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }
        fun state() = viewModel.uiState.value!!
        fun keys() = state().suggestions.map { it.key }
        assertEquals(emptyList<String>(), keys())

        viewModel.setRhythm(DayRhythm(bedtime = LocalTime.of(23, 0), waterGlasses = 6))
        assertEquals(listOf("sleep", "water"), keys())
        assertTrue(events.events.value.isEmpty())

        viewModel.accept(state().suggestions.last())
        assertEquals(3, events.events.value.size)
        assertEquals(listOf("sleep"), keys())

        viewModel.dismiss(state().suggestions.single())
        assertEquals(emptyList<String>(), keys())
        assertTrue(state().hasDismissed)

        viewModel.restoreDismissed()
        assertEquals(listOf("sleep"), keys())
        assertEquals(3, events.events.value.size)
    }
}
