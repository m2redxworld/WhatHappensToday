package com.m2redx.whtandroid.presentation.today

import com.m2redx.whtandroid.presentation.EventItem
import java.time.LocalTime

/** The plans of a day by what is left of them, each in the order of the day. */
internal data class DaySections(
    /** Ticked off, or over and never meant to be. */
    val done: List<EventItem> = emptyList(),
    /** Their time has passed without a tick. */
    val missed: List<EventItem> = emptyList(),
    /** Going on or still to come. */
    val open: List<EventItem> = emptyList(),
)

internal fun List<EventItem>.sectionsAt(now: LocalTime): DaySections {
    val (done, rest) = partition { it.isCompleted || (!it.event.type.isCompletable && it.isOverAt(now)) }
    val (missed, open) = rest.partition { it.isOverAt(now) }
    return DaySections(done, missed, open)
}

/** Without an end it gets an hour. All-day plans last as long as the day, and some go on after midnight. */
private fun EventItem.isOverAt(now: LocalTime): Boolean {
    val start = startTime?.takeUnless { event.isAllDay } ?: return false
    val end = endTime ?: start.plusHours(1)
    return end >= start && end <= now
}
