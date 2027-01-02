package com.m2redx.whtandroid.domain.model

import java.time.DayOfWeek
import java.time.LocalTime

/** How the user's days usually go, only used to suggest plans and times. Null or empty while they did not say. */
data class DayRhythm(
    val wakeUp: LocalTime? = null,
    val bedtime: LocalTime? = null,
    val breakfast: LocalTime? = null,
    val lunch: LocalTime? = null,
    val dinner: LocalTime? = null,
    /** Glasses to drink in a day. */
    val waterGlasses: Int? = null,
    /** Also vitamins; whatever is taken every day. */
    val medicines: List<String> = emptyList(),
    /** Also school. */
    val workDays: Set<DayOfWeek> = emptySet(),
    val workStart: LocalTime? = null,
    /** Earlier than [workStart] for a shift that goes on after midnight. */
    val workEnd: LocalTime? = null,
) {
    /** [time] when it is free on that [day], or else the end of work. Without a free moment left it stays [time]. */
    fun freeTime(day: DayOfWeek, time: LocalTime): LocalTime {
        if (workStart == null || workEnd == null || workStart == workEnd) return time
        val isOvernight = workEnd < workStart
        val isAtWork = when {
            !isOvernight -> day in workDays && time >= workStart && time < workEnd
            // The morning after.
            else -> day.minus(1) in workDays && time < workEnd
        }
        return if (isAtWork) workEnd else time
    }
}
