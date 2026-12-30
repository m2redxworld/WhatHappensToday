package com.m2redx.whtandroid.domain.plan

import com.m2redx.whtandroid.domain.model.Event
import java.time.LocalDate

/**
 * How well a repeating event has been kept up.
 *
 * @property due the days it was planned for, up to today.
 * @property done those on which it was completed.
 */
class Habit(val due: List<LocalDate>, val done: Set<LocalDate>, private val today: LocalDate) {

    /** Today still counts as open, so it does not end what went before. */
    val current: Int by lazy {
        val days = if (due.lastOrNull() == today && today !in done) due.dropLast(1) else due
        days.asReversed().takeWhile { it in done }.size
    }

    val best: Int by lazy {
        var longest = 0
        var length = 0
        due.forEach {
            length = if (it in done) length + 1 else 0
            longest = maxOf(longest, length)
        }
        longest
    }
}

/** Null for an event that does not repeat, or cannot be completed. */
fun Event.toHabit(completed: Set<LocalDate>, today: LocalDate): Habit? {
    val rule = recurrence
    val first = firstDate
    if (rule == null || first == null || !type.isCompletable) return null
    // The first day moves when the plan is changed, but what was done before that still counts.
    val start = minOf(first, completed.minOrNull() ?: first)
    val due = generateSequence(start) { it.plusDays(1) }.takeWhile { it <= today }.filter { rule.matches(it) }.toList()
    return Habit(due, completed.intersect(due.toSet()), today)
}

/** The same as [Habit.current] on [day], without looking further back than needed. */
fun Event.streakOn(day: LocalDate, completed: Set<LocalDate>): Int {
    val rule = recurrence
    if (rule == null || !type.isCompletable) return 0
    val earliest = completed.minOrNull() ?: return 0
    return generateSequence(if (day in completed) day else day.minusDays(1)) { it.minusDays(1) }
        .takeWhile { it >= earliest }
        .filter { rule.matches(it) }
        .takeWhile { it in completed }
        .count()
}
