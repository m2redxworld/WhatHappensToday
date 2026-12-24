package com.m2redx.whtandroid.presentation.cycle

import com.m2redx.whtandroid.domain.model.Period
import com.m2redx.whtandroid.domain.reminder.CycleReminder
import com.m2redx.whtandroid.domain.repository.CycleSettings
import com.m2redx.whtandroid.testing.FakeCurrentTime
import com.m2redx.whtandroid.testing.FakeCycleRepository
import com.m2redx.whtandroid.testing.FakeEventRepository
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CycleViewModelTest {

    private val today = LocalDate.of(2026, 12, 24)
    private val events = FakeEventRepository()
    private val cycles = FakeCycleRepository()
    private val viewModel by lazy {
        CycleViewModel(
            cycles, CycleReminder(cycles, events), FakeCurrentTime(today.atTime(12, 0).atZone(ZoneId.of("Europe/Istanbul"))),
        )
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun reminderDays() = events.events.value.map { it.firstDate }

    @Test
    fun `one reminder follows the forecast`() {
        val period = Period(today.minusDays(10))
        viewModel.savePeriod(period, null)
        assertTrue(reminderDays().isEmpty())

        viewModel.setSettings(CycleSettings(isOn = true))
        assertEquals(listOf(today.plusDays(16)), reminderDays())

        viewModel.savePeriod(Period(today.minusDays(8)), period)
        assertEquals(listOf(today.plusDays(18)), reminderDays())

        viewModel.setSettings(CycleSettings(isOn = true, reminds = false))
        assertTrue(reminderDays().isEmpty())

        viewModel.setSettings(CycleSettings(isOn = true))
        viewModel.removeAll()
        assertTrue(reminderDays().isEmpty())
    }

    @Test
    fun `only possible periods can be saved`() = runTest {
        val last = Period(today.minusDays(10), today.minusDays(6))
        cycles.periods.value = listOf(last)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }
        val state = viewModel.uiState.value!!

        assertTrue(state.canSave(Period(today), null))
        assertFalse(state.canSave(Period(today.plusDays(1)), null))
        assertFalse(state.canSave(Period(today.minusDays(1), today.plusDays(1)), null))
        assertFalse(state.canSave(Period(today, today.minusDays(1)), null))
        assertFalse(state.canSave(Period(today.minusDays(7)), null))
        assertTrue(state.canSave(Period(today.minusDays(7)), last))
    }
}
