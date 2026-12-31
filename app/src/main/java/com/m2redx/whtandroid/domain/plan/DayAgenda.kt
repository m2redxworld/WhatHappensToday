package com.m2redx.whtandroid.domain.plan

import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.RecurrenceRule
import com.m2redx.whtandroid.domain.reminder.CycleReminder
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters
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
 * @property next the next one to start; null when nothing with a time is ahead, and on any day but today.
 * @property others what else is still open, in the order of the day.
 * @property completed of all [completable] ones.
 * @property count of everything planned, also what is over.
 * @property isSpecial whether something is planned that is not there every day anyway.
 * @property changesAt when time alone makes this out of date.
 */
data class DayAgenda(
    val date: LocalDate,
    val next: EventOccurrence?,
    val others: List<EventOccurrence>,
    val completed: Int,
    val completable: Int,
    val count: Int,
    val isSpecial: Boolean,
    val changesAt: Instant,
)

/** @property days whole weeks, from Monday on, that hold the month of [today]. */
data class MonthAgenda(val today: LocalDate, val days: Map<LocalDate, DayAgenda>) {

    /** When time alone makes this out of date. */
    val changesAt: Instant get() = days.values.minOf { it.changesAt }

    val weeks: List<List<DayAgenda>> get() = days.values.chunked(7)
}

/** For showing the plan where others may see it, such as the home screen. */
class DayAgendaReader @Inject constructor(private val planReader: PlanReader, private val currentTime: CurrentTime) {

    /** Emits again whenever the plan changes, or time has made a difference. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<MonthAgenda> = currentTime.minutes
        .map { it.toLocalDate() to it.zone }
        .distinctUntilChanged()
        .flatMapLatest { (date, zone) ->
            // At midnight the time would otherwise be ahead of the plan for a moment.
            val timesOfDay = currentTime.minutes.filter { it.toLocalDate() == date && it.zone == zone }
            val month = YearMonth.from(date)
            val from = month.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val to = month.atEndOfMonth().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            combine(planReader.observeOccurrences(from, to, zone), timesOfDay) { occurrences, now ->
                val byDay = occurrences.groupBy { it.date }
                val days = generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }
                MonthAgenda(date, days.associateWith { agendaOf(it, byDay[it].orEmpty(), now) })
            }
        }
        .distinctUntilChanged()
}

internal fun agendaOf(date: LocalDate, occurrences: List<EventOccurrence>, now: ZonedDateTime): DayAgenda {
    // Private, so it is only shown inside the app.
    val shown = occurrences.filter { it.event.id != CycleReminder.EVENT_ID }
    val instant = now.toInstant()
    val open = shown.filter { !it.isCompleted && (it.event.type.isCompletable || !it.isOver(instant)) }
    val today = now.toLocalDate()
    val next = open.takeIf { date == today }?.firstOrNull { it.startAt != null && it.startAt > instant }
    val completable = shown.filter { it.event.type.isCompletable }
    return DayAgenda(
        date = date,
        next = next,
        others = open - setOfNotNull(next),
        completed = completable.count { it.isCompleted },
        completable = completable.size,
        count = shown.size,
        isSpecial = shown.any { !it.event.recurrence.isEveryDay() },
        changesAt = (open.flatMap { listOf(it.startAt, it.endAt) } + today.plusDays(1).atStartOfDay(now.zone).toInstant())
            .filterNotNull()
            .filter { it > instant }
            .minOrNull() ?: instant,
    )
}

private fun RecurrenceRule?.isEveryDay() =
    this == RecurrenceRule.Daily || this is RecurrenceRule.Weekly && days.size == DayOfWeek.entries.size

/** All-day ones last until the day is. */
private fun EventOccurrence.isOver(now: Instant): Boolean = startAt != null && (endAt ?: startAt) <= now
