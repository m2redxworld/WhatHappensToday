package com.m2redx.whtandroid.presentation.today

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.presentation.EventItem
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DaySectionsTest {

    private val noon = LocalTime.NOON

    @Test
    fun tasksWithoutATickAreMissedAndMeetingsAreJustOver() {
        val sections = listOf(
            item("ticked", EventType.TASK, "09:00", isCompleted = true),
            item("missed", EventType.TASK, "09:00"),
            item("meeting", EventType.EVENT, "09:00", "10:00"),
            item("later", EventType.TASK, "18:00"),
        ).sectionsAt(noon)

        assertEquals(listOf("ticked", "meeting"), sections.done.ids())
        assertEquals(listOf("missed"), sections.missed.ids())
        assertEquals(listOf("later"), sections.open.ids())
    }

    @Test
    fun whatIsStillGoingOnIsNotMissed() {
        val items = listOf(
            item("all day", EventType.TASK, "00:00", isAllDay = true),
            item("has an hour", EventType.TASK, "11:30"),
            item("until one", EventType.EVENT, "09:00", "13:00"),
        )
        assertEquals(items, items.sectionsAt(noon).open)
    }

    @Test
    fun plansMayGoOnAfterMidnight() {
        val items = listOf(item("party", EventType.EVENT, "22:00", "02:00"), item("late", EventType.TASK, "23:30"))
        assertEquals(items, items.sectionsAt(LocalTime.of(23, 59)).open)
    }

    private fun List<EventItem>.ids() = map { it.event.id }

    private fun item(
        id: String,
        type: EventType,
        start: String,
        end: String? = null,
        isCompleted: Boolean = false,
        isAllDay: Boolean = false,
    ) = EventItem(
        event = Event(
            id = id,
            title = id,
            description = null,
            type = type,
            startAt = 0,
            endAt = null,
            isAllDay = isAllDay,
            timezone = "Europe/Istanbul",
            recurrenceRule = null,
            reminderMinutesBefore = null,
            isCompleted = isCompleted,
            createdAt = 0,
            updatedAt = 0,
        ),
        scheduledDate = LocalDate.of(2026, 12, 22),
        startTime = LocalTime.parse(start),
        endTime = end?.let(LocalTime::parse),
        isCompleted = isCompleted,
    )
}
