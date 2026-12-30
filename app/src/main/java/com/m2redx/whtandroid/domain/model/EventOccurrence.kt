package com.m2redx.whtandroid.domain.model

import java.time.Instant
import java.time.LocalDate

/**
 * An [event] on one particular day.
 *
 * @property date day to show it under, in the viewer's time zone.
 * @property scheduledDate day in the event's own time zone. It does not change when the user travels,
 * so completions of recurring events are stored against it.
 * @property meeting set when this comes from the phone's calendar. Such an [event] is not in the app's database.
 * @property startAt null for all-day events.
 */
data class EventOccurrence(
    val event: Event,
    val date: LocalDate,
    val scheduledDate: LocalDate,
    val startAt: Instant?,
    val endAt: Instant?,
    val isCompleted: Boolean,
    val meeting: DeviceMeeting? = null,
    /** Null when there is no list, or nothing on it. */
    val listProgress: ListProgress? = null,
    /** Exercises logged for this day. */
    val exerciseCount: Int = 0,
    /** How often in a row a repeating event was done, up to and including this day. */
    val streak: Int = 0,
    /** Set when this is about taking one. */
    val medicine: Medicine? = null,
) {
    companion object {
        /** By day; within a day, all-day events first (they have no start), then by start time. */
        val DisplayOrder: Comparator<EventOccurrence> = compareBy({ it.date }, { it.startAt }, { it.event.title })
    }
}

/** Where to find a meeting in the phone's calendar: one instance of an event that may repeat. */
data class DeviceMeeting(val eventId: Long, val begin: Instant, val end: Instant)
