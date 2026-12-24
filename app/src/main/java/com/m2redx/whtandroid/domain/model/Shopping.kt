package com.m2redx.whtandroid.domain.model

import java.time.LocalDate

/**
 * Whatever belongs to an event on one day, such as its shopping list.
 *
 * @property date the [EventOccurrence.scheduledDate] of a recurring event. Null for one-off events, so that
 * their content comes along when they are moved to another day.
 */
data class EventDay(val eventId: String, val date: LocalDate?)

fun Event.dayFor(scheduledDate: LocalDate?) = EventDay(id, scheduledDate.takeIf { recurrence != null })

/** @property quantity as the user wrote it, such as "2 litre". */
data class ShoppingItem(
    val id: String,
    val name: String,
    val quantity: String?,
    val isChecked: Boolean,
)

data class ListProgress(val checked: Int, val total: Int)
