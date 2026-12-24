package com.m2redx.whtandroid.domain.model

data class ReminderSettings(
    val isEnabled: Boolean = true,
    /** Suggested for new events with a start time; null suggests none. */
    val defaultMinutesBefore: Int? = 15,
    /** Whether reminders ring like an alarm clock, unless an event says otherwise. */
    val isAlarm: Boolean = true,
)
