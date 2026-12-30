package com.m2redx.whtandroid.domain.reminder

import com.m2redx.whtandroid.domain.model.EventOccurrence
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** All-day events have no start to count back from, so their reminders count back from this time. */
val AllDayReminderTime: LocalTime = LocalTime.of(9, 0)

/** When to notify about this occurrence, or null if the user does not want to be reminded. */
fun EventOccurrence.reminderAt(displayZone: ZoneId): Instant? {
    val minutesBefore = event.effectiveReminderMinutes ?: return null
    val start = startAt ?: date.atTime(AllDayReminderTime).atZone(displayZone).toInstant()
    return start - Duration.ofMinutes(minutesBefore.toLong())
}

/** Wakes the app at one moment, even if it is not running. */
interface ReminderScheduler {
    /**
     * Replaces the previous moment.
     *
     * @param isAlarm the user expects to be woken, so the phone may not save power by being late.
     */
    fun schedule(at: Instant, isAlarm: Boolean)

    fun cancel()
}

interface ReminderNotifier {
    /** @param isAlarm rings until it is stopped, instead of a short sound. */
    fun show(occurrence: EventOccurrence, isAlarm: Boolean)

    fun showSummary(summary: MorningSummary)

    /** Rings at once, so that the user can hear whether it works. */
    fun showExample()
}

/** Remembers up to when reminders have been handled, so none is shown twice or lost while the phone is off. */
interface ReminderHistory {
    suspend fun lastCheck(): Instant?

    suspend fun setLastCheck(at: Instant?)

    /** The day of the last morning summary, or null while there are none. */
    suspend fun lastSummary(): LocalDate?

    suspend fun setLastSummary(day: LocalDate?)
}
