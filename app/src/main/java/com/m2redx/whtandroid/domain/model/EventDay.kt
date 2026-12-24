package com.m2redx.whtandroid.domain.model

import java.time.LocalDate

/**
 * Whatever belongs to an event on one day, such as its shopping list or workout.
 *
 * @property date the [EventOccurrence.scheduledDate] of a recurring event. Null for one-off events, so that
 * their content comes along when they are moved to another day.
 */
data class EventDay(val eventId: String, val date: LocalDate?)

fun Event.dayFor(scheduledDate: LocalDate?) = EventDay(id, scheduledDate.takeIf { recurrence != null })
