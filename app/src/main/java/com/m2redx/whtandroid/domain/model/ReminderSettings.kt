package com.m2redx.whtandroid.domain.model

import java.time.LocalTime

data class ReminderSettings(
    val isEnabled: Boolean = true,
    /** Suggested for new events with a start time; null suggests none. */
    val defaultMinutesBefore: Int? = 15,
    /** Whether reminders ring like an alarm clock, unless an event says otherwise. */
    val isAlarm: Boolean = true,
    /** When to sum up the day in one quiet notification; null for not at all. Works without the other reminders. */
    val summaryAt: LocalTime? = null,
)
