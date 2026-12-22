package com.m2redx.whtandroid.domain.model

import java.time.Instant
import java.time.LocalDate

/**
 * An [event] on one particular day.
 *
 * @property date day to show it under, in the viewer's time zone.
 * @property scheduledDate day in the event's own time zone. It does not change when the user travels,
 * so completions of recurring events are stored against it.
 * @property startAt null for all-day events.
 */
data class EventOccurrence(
    val event: Event,
    val date: LocalDate,
    val scheduledDate: LocalDate,
    val startAt: Instant?,
    val endAt: Instant?,
    val isCompleted: Boolean,
)
