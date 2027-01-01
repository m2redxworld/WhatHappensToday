package com.m2redx.whtandroid.presentation.today

import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.LoadedDays
import java.time.LocalDate
import java.time.LocalTime

data class TodayUiState(
    val today: LocalDate,
    val now: LocalTime,
    /** The day on screen. Opens on today, and the user can swipe to others. */
    val selectedDate: LocalDate = today,
    val days: LoadedDays,
    val undatedItems: List<EventItem> = emptyList(),
    /** Not done on the days before today, latest first. */
    val leftovers: List<EventItem> = emptyList(),
    val updateFailed: Boolean = false,
    /** Null while no account is connected. */
    val profile: Profile? = null,
    /** Whether this build can share a list. */
    val hasSharedList: Boolean = false,
) {
    /** The next open item of a day that starts later than now; null for days that have passed. */
    fun nextItemOn(date: LocalDate): EventItem? = when {
        date < today -> null
        else -> days[date]?.firstOrNull { item ->
            !item.isCompleted && item.startTime != null && (date > today || item.startTime > now)
        }
    }
}

val List<EventItem>.completableCount: Int get() = count { it.event.type.isCompletable }
val List<EventItem>.completedCount: Int get() = count { it.event.type.isCompletable && it.isCompleted }
