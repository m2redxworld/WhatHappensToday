package com.m2redx.whtandroid.domain.model

import java.time.LocalTime

/**
 * Something taken regularly. Every time of day has an ordinary event that carries the medicine's ID.
 *
 * @property halvesPerDose counted in halves, because tablets are often split.
 * @property remainingHalves what is left at home; null when the user does not keep count.
 * @property times in the order of the day.
 * @property dosesPerWeek fewer than seven for each of the [times] when some days are left out.
 */
data class Medicine(
    val id: String,
    val name: String,
    val halvesPerDose: Int,
    val remainingHalves: Int?,
    val times: List<LocalTime>,
    val dosesPerWeek: Int = times.size * 7,
) {
    /** Whole days that what is left will last; null when that is not known. */
    val daysLeft: Int?
        get() = if (remainingHalves == null || dosesPerWeek == 0) null else remainingHalves * 7 / (halvesPerDose * dosesPerWeek)

    /** Time to get a new box. */
    val isRunningLow: Boolean get() = daysLeft.let { it != null && it <= LOW_DAYS }

    private companion object {
        const val LOW_DAYS = 5
    }
}
