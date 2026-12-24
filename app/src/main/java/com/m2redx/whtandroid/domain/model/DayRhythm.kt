package com.m2redx.whtandroid.domain.model

import java.time.LocalTime

/** How the user's days usually go, only used to suggest reminders. Null or empty while they did not say. */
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
)
