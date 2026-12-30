package com.m2redx.whtandroid.data.repository

import com.m2redx.whtandroid.data.local.EventCompletionEntity
import com.m2redx.whtandroid.data.local.EventDao
import com.m2redx.whtandroid.data.local.ONE_OFF_DAY
import com.m2redx.whtandroid.data.local.WaterEntity
import com.m2redx.whtandroid.data.local.toDomain
import com.m2redx.whtandroid.data.local.toEntity
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.waterGlasses
import com.m2redx.whtandroid.domain.recurrence.OccurrenceCalculator
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.Undo
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** Keeps events in the on-device database, so everything works without a connection. */
class OfflineEventRepository @Inject constructor(
    private val eventDao: EventDao,
    private val occurrenceCalculator: OccurrenceCalculator,
    private val clock: Clock,
) : EventRepository {

    override fun observeOccurrences(
        from: LocalDate,
        to: LocalDate,
        displayZone: ZoneId,
    ): Flow<List<EventOccurrence>> {
        // Events carry their own zone, so query a day more on each side; the calculator trims the result.
        val firstDay = from.minusDays(1)
        val lastDay = to.plusDays(1)

        return combine(
            eventDao.observeCandidates(
                startInclusive = firstDay.utcStartMillis(),
                endExclusive = lastDay.plusDays(1).utcStartMillis(),
            ),
            eventDao.observeCompletions(firstDay.toEpochDay(), lastDay.toEpochDay()),
        ) { events, completions ->
            val completedDates = completions.groupBy(
                keySelector = { it.eventId },
                valueTransform = { LocalDate.ofEpochDay(it.scheduledEpochDay) },
            )
            events.flatMap { entity ->
                occurrenceCalculator.occurrencesBetween(
                    event = entity.toDomain(),
                    from = from,
                    to = to,
                    displayZone = displayZone,
                    completedDates = completedDates[entity.id].orEmpty().toSet(),
                )
            }.sortedWith(EventOccurrence.DisplayOrder)
        }.flowOn(Dispatchers.Default)
    }

    override fun observeUndatedEvents(): Flow<List<Event>> =
        eventDao.observeUndated().map { events -> events.map { it.toDomain() } }

    override fun observeCompletedDays(): Flow<Map<String, Set<LocalDate>>> = eventDao.observeAllCompletions()
        .map { rows ->
            rows.groupBy({ it.eventId }, { LocalDate.ofEpochDay(it.scheduledEpochDay) }).mapValues { (_, days) -> days.toSet() }
        }
        .flowOn(Dispatchers.Default)

    override fun observeChanges(): Flow<Unit> = eventDao.observeCount().map { }

    override suspend fun getEvent(id: String): Event? = eventDao.findById(id)?.toDomain()

    override suspend fun saveEvent(event: Event) {
        val existing = getEvent(event.id)
        val wasRecurring = existing?.let { it.recurrence != null }
        val isRecurring = event.recurrence != null
        val day = (event.firstDate ?: existing?.firstDate)?.toEpochDay()
        when {
            wasRecurring == null || wasRecurring == isRecurring || day == null -> eventDao.upsert(event.toEntity())
            isRecurring -> eventDao.upsertMovingContent(event.toEntity(), from = ONE_OFF_DAY, to = day)
            else -> eventDao.upsertMovingContent(event.toEntity(), from = day, to = ONE_OFF_DAY)
        }
    }

    override suspend fun deleteEvent(id: String): Undo {
        val deleted = eventDao.deleteWithContent(id)
        return Undo { deleted?.let { eventDao.restore(it) } }
    }

    override suspend fun setCompleted(event: Event, scheduledDate: LocalDate?, isCompleted: Boolean) {
        if (event.recurrence == null) {
            val now = clock.instant()
            val day = event.firstDate ?: now.atZone(ZoneId.systemDefault()).toLocalDate()
            val water = event.waterGlasses?.let { WaterEntity(day.toEpochDay(), it) }
            eventDao.setCompleted(event.id, isCompleted, updatedAt = now.toEpochMilli(), water = water)
            return
        }

        requireNotNull(scheduledDate) { "A recurring event is completed one day at a time" }
        val completion = EventCompletionEntity(event.id, scheduledDate.toEpochDay())
        eventDao.setCompleted(completion, isCompleted, event.waterGlasses)
    }

    private fun LocalDate.utcStartMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}
