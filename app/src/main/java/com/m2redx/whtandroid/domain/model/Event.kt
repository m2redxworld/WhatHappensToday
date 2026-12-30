package com.m2redx.whtandroid.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * A planned item as the user saved it. What appears on a given day is an [EventOccurrence].
 *
 * All timestamps are epoch milliseconds.
 *
 * @property startAt null for tasks without a date. For all-day events, any moment of that day in [timezone].
 * @property timezone IANA zone ID the event was planned in; recurring events keep their local time in this zone.
 * @property recurrenceRule RRULE text understood by [RecurrenceRule.parse], or null for a one-off event.
 * @property reminderMinutesBefore null for no reminder. See [effectiveReminderMinutes].
 * @property petId the pet it takes care of, if any.
 * @property medicineId the medicine that is taken, if any. Completing the event uses up a dose.
 * @property ringsAsAlarm whether the reminder rings until it is stopped; null follows [ReminderSettings.isAlarm].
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
    val category: EventCategory = EventCategory.GENERAL,
    val petId: String? = null,
    val ringsAsAlarm: Boolean? = null,
    val medicineId: String? = null,
) {
    /** Null for one-off events and for rules the app does not support, which are treated as one-off. */
    val recurrence: RecurrenceRule?
        get() = recurrenceRule?.let(RecurrenceRule::parse)

    /** The first day it takes place, in its own [timezone]. Null without a date. */
    val firstDate: LocalDate?
        get() {
            val start = startAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.of(timezone)).toLocalDate() }
            val rule = recurrence
            if (start == null || rule == null) return start
            // A weekly event can start on a day that is not one of its weekdays.
            return rule.firstFrom(start)
        }

    /**
     * The same one-off event on another day, at the same local time. Without a date it becomes an all-day one.
     */
    fun movedTo(date: LocalDate): Event {
        require(recurrence == null) { "A repeating event has no single day to move" }
        val zone = ZoneId.of(timezone)
        val from = firstDate
            ?: return copy(startAt = date.atStartOfDay(zone).toInstant().toEpochMilli(), endAt = null, isAllDay = true)
        val days = ChronoUnit.DAYS.between(from, date)
        fun Long.moved() = Instant.ofEpochMilli(this).atZone(zone).plusDays(days).toInstant().toEpochMilli()
        return copy(startAt = startAt?.moved(), endAt = endAt?.moved())
    }

    /** An event of type reminder exists to remind, so it does that at its start unless told otherwise. */
    val effectiveReminderMinutes: Int?
        get() = reminderMinutesBefore ?: if (type == EventType.REMINDER) 0 else null
}
