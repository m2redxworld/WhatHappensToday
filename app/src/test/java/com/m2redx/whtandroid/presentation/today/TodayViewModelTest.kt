package com.m2redx.whtandroid.presentation.today

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.plan.PlanReader
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.testing.FakeCurrentTime
import com.m2redx.whtandroid.testing.FakeDeviceCalendarRepository
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeMedicineRepository
import com.m2redx.whtandroid.testing.FakeProfileRepository
import com.m2redx.whtandroid.testing.FakeSettingsRepository
import com.m2redx.whtandroid.testing.FakeSharedListRepository
import com.m2redx.whtandroid.testing.FakeShoppingRepository
import com.m2redx.whtandroid.testing.FakeWorkoutRepository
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModelTest {

    private val today = LocalDate.of(2026, 12, 22)
    private val time = FakeCurrentTime(today.atTime(12, 0).atZone(ISTANBUL))
    private val repository = FakeEventRepository()
    private val shopping = FakeShoppingRepository()
    private val workouts = FakeWorkoutRepository()
    private val planReader = PlanReader(repository, FakeDeviceCalendarRepository(), FakeSettingsRepository(), shopping, workouts, FakeMedicineRepository())
    private val viewModel by lazy { TodayViewModel(repository, planReader, shopping, workouts, FakeProfileRepository(), FakeSharedListRepository(), time) }

    private val state get() = checkNotNull(viewModel.uiState.value)
    private val items get() = checkNotNull(state.days[state.selectedDate])

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `day without events is empty, not loading`() = runTest {
        observeState()

        assertEquals(today, state.selectedDate)
        assertTrue(items.isEmpty())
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
        assertEquals("next", state.nextItemOn(today)?.event?.id)

        time.minutes.value = today.atTime(18, 0).atZone(ISTANBUL)
        assertNull(state.nextItemOn(today))
    }

    @Test
    fun `progress ignores events that cannot be completed`() = runTest {
        repository.events.value = listOf(
            event("meeting", today.atTime(9, 0)).copy(type = EventType.EVENT),
            event("task", today.atTime(10, 0)),
        )
        observeState()
        assertEquals(0 to 1, items.run { completedCount to completableCount })

        viewModel.setCompleted(items.last(), isCompleted = true)

        assertEquals(1 to 1, items.run { completedCount to completableCount })
    }

    @Test
    fun `undated events are listed separately`() = runTest {
        repository.events.value = listOf(event("undated", null), event("dated", today.atTime(9, 0)))
        observeState()

        assertEquals(listOf("dated"), items.map { it.event.id })
        assertEquals(listOf("undated"), state.undatedItems.map { it.event.id })
    }

    @Test
    fun `list moves to the new day at midnight`() = runTest {
        repository.events.value = listOf(event("tomorrow", today.plusDays(1).atTime(9, 0)))
        observeState()
        assertTrue(items.isEmpty())

        time.minutes.value = today.plusDays(1).atStartOfDay(ISTANBUL)

        assertEquals(today.plusDays(1), state.selectedDate)
        assertEquals(listOf("tomorrow"), items.map { it.event.id })
    }

    @Test
    fun `picked day stays at midnight and its first open item is next`() = runTest {
        val friday = today.plusDays(3)
        repository.events.value = listOf(event("early", friday.atTime(8, 0)), event("late", friday.atTime(20, 0)))
        observeState()

        viewModel.selectDate(friday)
        time.minutes.value = today.plusDays(1).atStartOfDay(ISTANBUL)

        assertEquals(friday, state.selectedDate)
        assertEquals(listOf("early", "late"), items.map { it.event.id })
        assertEquals("early", state.nextItemOn(friday)?.event?.id)
        // Neighbours are there before the user swipes to them; days further away are not known yet.
        assertEquals(emptyList<EventItem>(), state.days[friday.plusDays(1)])
        assertNull(state.days[friday.plusDays(30)])
    }

    @Test
    fun `nothing is next on a day that has passed`() = runTest {
        repository.events.value = listOf(event("missed", today.minusDays(1).atTime(20, 0)))
        observeState()

        assertNull(state.nextItemOn(today.minusDays(1)))
    }

    @Test
    fun `open one-off events of the last week are left over, latest first`() = runTest {
        val yesterday = today.minusDays(1).atTime(9, 0)
        repository.events.value = listOf(
            event("older", yesterday.minusDays(2)),
            event("yesterday", yesterday),
            event("done", yesterday).copy(isCompleted = true),
            event("meeting", yesterday).copy(type = EventType.EVENT),
            event("daily", yesterday).copy(recurrenceRule = "FREQ=DAILY"),
            event("long ago", yesterday.minusDays(7)),
            event("today", today.atTime(9, 0)),
        )
        observeState()
        assertEquals(listOf("yesterday", "older"), state.leftovers.map { it.event.id })

        viewModel.setCompleted(state.leftovers.first(), isCompleted = true)
        assertEquals(listOf("older"), state.leftovers.map { it.event.id })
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
