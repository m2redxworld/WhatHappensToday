package com.m2redx.whtandroid.presentation

import com.m2redx.whtandroid.domain.model.DeviceMeeting
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.ListProgress
import com.m2redx.whtandroid.domain.model.Medicine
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
    /** Set when this comes from the phone's calendar and can only be changed there. */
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
    /** Unique within a list, even when a recurring event appears more than once. */
    val key: String get() = "${event.id}@$scheduledDate"
}

fun EventOccurrence.toItem(displayZone: ZoneId) = EventItem(
    event = event,
    scheduledDate = scheduledDate,
    startTime = startAt?.atZone(displayZone)?.toLocalTime(),
    endTime = endAt?.atZone(displayZone)?.toLocalTime(),
    isCompleted = isCompleted,
    meeting = meeting,
    listProgress = listProgress,
    exerciseCount = exerciseCount,
    streak = streak,
    medicine = medicine,
)

fun Event.toUndatedItem(listProgress: ListProgress?, exerciseCount: Int) = EventItem(
    event = this,
    scheduledDate = null,
    startTime = null,
    endTime = null,
    isCompleted = isCompleted,
    listProgress = listProgress,
    exerciseCount = exerciseCount,
)
