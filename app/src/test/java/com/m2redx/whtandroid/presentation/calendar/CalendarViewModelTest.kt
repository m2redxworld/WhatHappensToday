package com.m2redx.whtandroid.presentation.calendar

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.plan.PlanReader
import com.m2redx.whtandroid.testing.FakeCurrentTime
import com.m2redx.whtandroid.testing.FakeCycleRepository
import com.m2redx.whtandroid.testing.FakeDeviceCalendarRepository
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeMedicineRepository
import com.m2redx.whtandroid.testing.FakeSettingsRepository
import com.m2redx.whtandroid.testing.FakeShoppingRepository
import com.m2redx.whtandroid.testing.FakeWorkoutRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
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
class CalendarViewModelTest {

    private val today = LocalDate.of(2026, 12, 22)
    private val time = FakeCurrentTime(today.atTime(12, 0).atZone(ISTANBUL))
    private val repository = FakeEventRepository()
    private val shopping = FakeShoppingRepository()
    private val workouts = FakeWorkoutRepository()
    private val planReader = PlanReader(repository, FakeDeviceCalendarRepository(), FakeSettingsRepository(), shopping, workouts, FakeMedicineRepository())
    private val viewModel by lazy { CalendarViewModel(repository, planReader, FakeCycleRepository(), time) }
    private val state get() = checkNotNull(viewModel.uiState.value)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `weeks start on Monday and cover the whole month`() {
        val weeks = YearMonth.of(2026, 12).toWeeks()

        assertEquals(5, weeks.size)
        assertTrue(weeks.all { it.size == 7 })
        assertNull(weeks.first()[0])
        assertEquals(LocalDate.of(2026, 12, 1), weeks.first()[1])
        assertEquals((1..31).toList(), weeks.flatten().filterNotNull().map { it.dayOfMonth })
        weeks.forEach { week ->
            week.forEachIndexed { index, day -> if (day != null) assertEquals(DayOfWeek.of(index + 1), day.dayOfWeek) }
        }
        // Starts on a Monday and has exactly four weeks.
        assertEquals(4, YearMonth.of(2027, 2).toWeeks().size)
    }

    @Test
    fun `opens on today and shows the events of the day that is picked`() = runTest {
        repository.events.value = listOf(event("today", today), event("friday", today.plusDays(3)))
        observeState()
        assertEquals(listOf("today"), state.selectedItems.map { it.event.id })

        viewModel.selectDate(today.plusDays(3))

        assertEquals(listOf("friday"), state.selectedItems.map { it.event.id })
        assertEquals(1, state.itemsOn(today).size)
    }

    @Test
    fun `other months open on their first day, the current one on today`() = runTest {
        repository.events.value = listOf(event("new year", LocalDate.of(2027, 1, 1)))
        observeState()

        viewModel.showNextMonth()
        assertEquals(LocalDate.of(2027, 1, 1), state.selectedDate)
        assertEquals(listOf("new year"), state.selectedItems.map { it.event.id })

        viewModel.showPreviousMonth()
        assertEquals(today, state.selectedDate)

        viewModel.showPreviousMonth()
        assertEquals(LocalDate.of(2026, 11, 1), state.selectedDate)
    }

    @Test
    fun `days next to the month are loaded, so they can be swiped to`() = runTest {
        repository.events.value = listOf(event("new year", LocalDate.of(2027, 1, 1)))
        observeState()

        assertEquals(listOf("new year"), state.itemsOn(LocalDate.of(2027, 1, 1)).map { it.event.id })
    }

    @Test
    fun `at midnight today moves on, but a picked day stays`() = runTest {
        observeState()
        time.minutes.value = today.plusDays(1).atStartOfDay(ISTANBUL)
        assertEquals(today.plusDays(1), state.selectedDate)

        viewModel.selectDate(today)
        time.minutes.value = today.plusDays(2).atStartOfDay(ISTANBUL)

        assertEquals(today, state.selectedDate)
        assertEquals(today.plusDays(2), state.today)
    }

    @Test
    fun `completing an item updates the day`() = runTest {
        repository.events.value = listOf(event("task", today))
        observeState()

        viewModel.setCompleted(state.selectedItems.single(), isCompleted = true)

        assertTrue(state.selectedItems.single().isCompleted)
    }

    private fun TestScope.observeState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun event(id: String, date: LocalDate) = Event(
        id = id,
        title = id,
        description = null,
        type = EventType.TASK,
        startAt = date.atTime(9, 0).atZone(ISTANBUL).toInstant().toEpochMilli(),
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
