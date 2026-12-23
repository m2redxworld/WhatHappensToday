package com.m2redx.whtandroid.domain.model

/**
 * A planned item as the user saved it. What appears on a given day is an [EventOccurrence].
 *
 * All timestamps are epoch milliseconds.
 *
 * @property startAt null for tasks without a date. For all-day events, any moment of that day in [timezone].
 * @property timezone IANA zone ID the event was planned in; recurring events keep their local time in this zone.
 * @property recurrenceRule RRULE text understood by [RecurrenceRule.parse], or null for a one-off event.
 * @property reminderMinutesBefore null for no reminder. See [effectiveReminderMinutes].
 * @property isCompleted only meaningful for one-off events; recurring events are completed per day.
 */
data class Event(
    val id: String,
    val title: String,
    val description: String?,
    val type: EventType,
    val startAt: Long?,
    val endAt: Long?,
    val isAllDay: Boolean,
    val timezone: String,
    val recurrenceRule: String?,
    val reminderMinutesBefore: Int?,
    val isCompleted: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
) {
    /** Null for one-off events and for rules the app does not support, which are treated as one-off. */
    val recurrence: RecurrenceRule?
        get() = recurrenceRule?.let(RecurrenceRule::parse)

    /** An event of type reminder exists to remind, so it does that at its start unless told otherwise. */
    val effectiveReminderMinutes: Int?
        get() = reminderMinutesBefore ?: if (type == EventType.REMINDER) 0 else null
}
