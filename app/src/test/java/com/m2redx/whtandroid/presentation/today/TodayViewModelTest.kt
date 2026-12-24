package com.m2redx.whtandroid.presentation.today

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.plan.PlanReader
import com.m2redx.whtandroid.testing.FakeCurrentTime
import com.m2redx.whtandroid.testing.FakeDeviceCalendarRepository
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeProfileRepository
import com.m2redx.whtandroid.testing.FakeSettingsRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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
class TodayViewModelTest {

    private val today = LocalDate.of(2026, 12, 22)
    private val time = FakeCurrentTime(today.atTime(12, 0).atZone(ISTANBUL))
    private val repository = FakeEventRepository()
    private val planReader = PlanReader(repository, FakeDeviceCalendarRepository(), FakeSettingsRepository())
    private val viewModel by lazy { TodayViewModel(repository, planReader, FakeProfileRepository(), time) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `day without events is empty, not loading`() = runTest {
        observeState()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(today, viewModel.uiState.value.date)
        assertTrue(viewModel.uiState.value.items.isEmpty())
    }

    @Test
    fun `next item is the first open one later today`() = runTest {
        repository.events.value = listOf(
            event("past", today.atTime(9, 0)),
            event("done", today.atTime(13, 0)).copy(isCompleted = true),
            event("next", today.atTime(14, 0)),
            event("later", today.atTime(18, 0)),
        )
        observeState()
        assertEquals("next", viewModel.uiState.value.nextItem?.event?.id)

        time.minutes.value = today.atTime(18, 0).atZone(ISTANBUL)
        assertNull(viewModel.uiState.value.nextItem)
    }

    @Test
    fun `progress ignores events that cannot be completed`() = runTest {
        repository.events.value = listOf(
            event("meeting", today.atTime(9, 0)).copy(type = EventType.EVENT),
            event("task", today.atTime(10, 0)),
        )
        observeState()
        assertEquals(0 to 1, viewModel.uiState.value.run { completedCount to completableCount })

        viewModel.setCompleted(viewModel.uiState.value.items.last(), isCompleted = true)

        assertEquals(1 to 1, viewModel.uiState.value.run { completedCount to completableCount })
    }

    @Test
    fun `undated events are listed separately`() = runTest {
        repository.events.value = listOf(event("undated", null), event("dated", today.atTime(9, 0)))
        observeState()

        assertEquals(listOf("dated"), viewModel.uiState.value.items.map { it.event.id })
        assertEquals(listOf("undated"), viewModel.uiState.value.undatedItems.map { it.event.id })
    }

    @Test
    fun `list moves to the new day at midnight`() = runTest {
        repository.events.value = listOf(event("tomorrow", today.plusDays(1).atTime(9, 0)))
        observeState()
        assertTrue(viewModel.uiState.value.items.isEmpty())

        time.minutes.value = today.plusDays(1).atStartOfDay(ISTANBUL)

        assertEquals(today.plusDays(1), viewModel.uiState.value.date)
        assertEquals(listOf("tomorrow"), viewModel.uiState.value.items.map { it.event.id })
    }

    private fun TestScope.observeState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun event(id: String, start: LocalDateTime?) = Event(
        id = id,
        title = id,
        description = null,
        type = EventType.TASK,
        startAt = start?.atZone(ISTANBUL)?.toInstant()?.toEpochMilli(),
        endAt = null,
        isAllDay = false,
        timezone = ISTANBUL.id,
        recurrenceRule = null,
        reminderMinutesBefore = null,
        isCompleted = false,
        createdAt = 0,
        updatedAt = 0,
    )

    private companion object {
        val ISTANBUL: ZoneId = ZoneId.of("Europe/Istanbul")
    }
}
