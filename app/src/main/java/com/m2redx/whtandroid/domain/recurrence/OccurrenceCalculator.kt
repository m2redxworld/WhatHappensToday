package com.m2redx.whtandroid.domain.recurrence

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventOccurrence
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** Works out on which days an event appears. */
class OccurrenceCalculator @Inject constructor() {

    /**
     * Returns the occurrences of [event] shown from [from] to [to], both inclusive, in date order.
     *
     * Events without a date have none. An event that runs past midnight appears on its start day only.
     * If the recurrence rule is not supported, only the first occurrence is returned.
     *
     * @param displayZone time zone of the person looking at the plan.
     * @param completedDates [EventOccurrence.scheduledDate]s on which a recurring event was completed.
     */
    fun occurrencesBetween(
        event: Event,
        from: LocalDate,
        to: LocalDate,
        displayZone: ZoneId,
        completedDates: Set<LocalDate> = emptySet(),
    ): List<EventOccurrence> {
        val firstStart = event.startAt?.let(Instant::ofEpochMilli) ?: return emptyList()
        val eventZone = zoneOrNull(event.timezone) ?: displayZone
        val firstLocalStart = firstStart.atZone(eventZone)
        val firstDate = firstLocalStart.toLocalDate()
        val rule = event.recurrence

        val scheduledDates = if (rule == null) {
            sequenceOf(firstDate)
        } else {
            // The same moment can fall on neighbouring dates in two zones, so look one day further each way.
            generateSequence(maxOf(firstDate, from.minusDays(1))) { it.plusDays(1) }
                .takeWhile { it <= to.plusDays(1) }
                .filter(rule::matches)
        }

        return scheduledDates.map { scheduledDate ->
            val start = scheduledDate.atTime(firstLocalStart.toLocalTime()).atZone(eventZone).toInstant()
            EventOccurrence(
                event = event,
                date = if (event.isAllDay) scheduledDate else start.atZone(displayZone).toLocalDate(),
                scheduledDate = scheduledDate,
                startAt = start.takeUnless { event.isAllDay },
                endAt = event.endAt
                    ?.takeUnless { event.isAllDay }
                    ?.let { start.plusMillis(it - event.startAt) },
                isCompleted = if (rule == null) event.isCompleted else scheduledDate in completedDates,
            )
        }.filter { it.date in from..to }.toList()
    }

    private fun zoneOrNull(id: String): ZoneId? = try {
        ZoneId.of(id)
    } catch (_: DateTimeException) {
        // Zone data differs between Android versions; showing the event in the viewer's zone beats hiding it.
        null
    }
}
