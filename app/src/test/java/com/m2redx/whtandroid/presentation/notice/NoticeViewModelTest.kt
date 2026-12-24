package com.m2redx.whtandroid.presentation.notice

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.testing.FakeEventRepository
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoticeViewModelTest {

    private val today = LocalDate.of(2026, 12, 22)
    private val clock = Clock.fixed(Instant.parse("2026-12-22T14:05:00Z"), ZoneOffset.UTC)
    private val repository = FakeEventRepository()
    private val viewModel by lazy { NoticeViewModel(repository, clock) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `moved events keep their time and can be put back`() {
        val call = event("call", today.minusDays(3).atTime(18, 0)).let { it.copy(endAt = it.startAt!! + 3_600_000) }
        val idea = event("idea", null)
        repository.events.value = listOf(call, idea)

        viewModel.move(listOf(call, idea), today)

        val (movedCall, movedIdea) = listOf("call", "idea").map { id -> repository.events.value.single { it.id == id } }
        assertEquals(today.atTime(18, 0).toMillis(), movedCall.startAt)
        assertEquals(today.atTime(19, 0).toMillis(), movedCall.endAt)
        assertEquals(today, movedIdea.firstDate)
        assertTrue(movedIdea.isAllDay)

        viewModel.undo(viewModel.notice.value as Notice.Moved)
        assertEquals(setOf(call, idea), repository.events.value.toSet())
        assertNull(viewModel.notice.value)
    }

    @Test
    fun `a deleted event can be put back`() {
        val event = event("call", today.atTime(18, 0))
        repository.events.value = listOf(event)

        viewModel.delete(event)
        assertTrue(repository.events.value.isEmpty())

        viewModel.undo(viewModel.notice.value as Notice.Deleted)
        assertEquals(listOf(event), repository.events.value)
    }

    private fun LocalDateTime.toMillis() = atZone(ISTANBUL).toInstant().toEpochMilli()

    private fun event(id: String, start: LocalDateTime?) = Event(
        id = id,
        title = id,
        description = null,
        type = EventType.TASK,
        startAt = start?.toMillis(),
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
