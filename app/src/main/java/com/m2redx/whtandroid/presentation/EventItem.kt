package com.m2redx.whtandroid.presentation

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventOccurrence
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** An event as shown in a list. */
data class EventItem(
    val event: Event,
    /** The day to complete; null for events without a date. */
    val scheduledDate: LocalDate?,
    val startTime: LocalTime?,
    val endTime: LocalTime?,
    val isCompleted: Boolean,
) {
    /** Unique within a list, even when a recurring event appears more than once. */
    val key: String get() = "${event.id}@$scheduledDate"
}

fun EventOccurrence.toItem(displayZone: ZoneId) = EventItem(
    event = event,
    scheduledDate = scheduledDate,
    startTime = startAt?.atZone(displayZone)?.toLocalTime(),
    endTime = endAt?.atZone(displayZone)?.toLocalTime(),
    isCompleted = isCompleted,
)

fun Event.toUndatedItem() = EventItem(
    event = this,
    scheduledDate = null,
    startTime = null,
    endTime = null,
    isCompleted = isCompleted,
)
