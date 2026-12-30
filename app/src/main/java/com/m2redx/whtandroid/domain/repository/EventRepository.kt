package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventOccurrence
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

/** Takes back what was just done. */
fun interface Undo {
    suspend operator fun invoke()
}

interface EventRepository {

    /**
     * Occurrences shown from [from] to [to], both inclusive, as seen in [displayZone].
     * Ordered by day; within a day, all-day events come first, then by start time.
     */
    fun observeOccurrences(from: LocalDate, to: LocalDate, displayZone: ZoneId): Flow<List<EventOccurrence>>

    /** Events without a date: open ones first, newest first. */
    fun observeUndatedEvents(): Flow<List<Event>>

    /** The days on which each repeating event was completed, by event ID. */
    fun observeCompletedDays(): Flow<Map<String, Set<LocalDate>>>

    /** Emits at once, and again whenever any event has been added, changed or removed. */
    fun observeChanges(): Flow<Unit>

    suspend fun getEvent(id: String): Event?

    /** Creates the event, or updates the one with the same ID. */
    suspend fun saveEvent(event: Event)

    /** @return puts the event back as it was, with its completed days, lists and workouts. */
    suspend fun deleteEvent(id: String): Undo

    /**
     * Marks an event as done or not done.
     *
     * @param scheduledDate which day of a recurring event to change; ignored for one-off events.
     */
    suspend fun setCompleted(event: Event, scheduledDate: LocalDate?, isCompleted: Boolean)
}
