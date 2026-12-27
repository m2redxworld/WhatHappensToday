package com.m2redx.whtandroid.domain.plan

import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.reminder.CycleReminder
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * What is left of a day.
 *
 * @property next the next one to start; null when nothing with a time is ahead.
 * @property others what else is still open, in the order of the day.
 * @property completed of all [completable] ones.
 * @property changesAt when time alone makes this out of date.
 */
data class DayAgenda(
    val date: LocalDate,
    val next: EventOccurrence?,
    val others: List<EventOccurrence>,
    val completed: Int,
    val completable: Int,
    val changesAt: Instant,
)

/** For showing the day where others may see it, such as the home screen. */
class DayAgendaReader @Inject constructor(private val planReader: PlanReader, private val currentTime: CurrentTime) {

    /** Emits again whenever the plan changes, or time has made a difference. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<DayAgenda> = currentTime.minutes
        .map { it.toLocalDate() to it.zone }
        .distinctUntilChanged()
        .flatMapLatest { (date, zone) ->
            // At midnight the time would otherwise be ahead of the plan for a moment.
            val timesOfDay = currentTime.minutes.filter { it.toLocalDate() == date && it.zone == zone }
            combine(planReader.observeOccurrences(date, date, zone), timesOfDay) { occurrences, now ->
                agendaOf(date, occurrences, now)
            }
        }
        .distinctUntilChanged()
}

internal fun agendaOf(date: LocalDate, occurrences: List<EventOccurrence>, now: ZonedDateTime): DayAgenda {
    // Private, so it is only shown inside the app.
    val shown = occurrences.filter { it.event.id != CycleReminder.EVENT_ID }
    val instant = now.toInstant()
    val open = shown.filter { !it.isCompleted && (it.event.type.isCompletable || !it.isOver(instant)) }
    val next = open.firstOrNull { it.startAt != null && it.startAt > instant }
    val completable = shown.filter { it.event.type.isCompletable }
    return DayAgenda(
        date = date,
        next = next,
        others = open - setOfNotNull(next),
        completed = completable.count { it.isCompleted },
        completable = completable.size,
        changesAt = (open.flatMap { listOf(it.startAt, it.endAt) } + date.plusDays(1).atStartOfDay(now.zone).toInstant())
            .filterNotNull()
            .filter { it > instant }
            .minOrNull() ?: instant,
    )
}

/** All-day ones last until the day is. */
private fun EventOccurrence.isOver(now: Instant): Boolean = startAt != null && (endAt ?: startAt) <= now
