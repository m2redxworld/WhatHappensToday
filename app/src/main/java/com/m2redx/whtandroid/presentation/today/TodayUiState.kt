package com.m2redx.whtandroid.presentation.today

import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.presentation.EventItem
import java.time.LocalDate
import java.time.LocalTime

data class TodayUiState(
    val isLoading: Boolean = true,
    val date: LocalDate? = null,
    val now: LocalTime? = null,
    val items: List<EventItem> = emptyList(),
    val undatedItems: List<EventItem> = emptyList(),
    /** The next open item that starts later today. */
    val nextItem: EventItem? = null,
    val updateFailed: Boolean = false,
    /** Null while no account is connected. */
    val profile: Profile? = null,
) {
    val completableCount: Int get() = items.count { it.event.type.isCompletable }
    val completedCount: Int get() = items.count { it.event.type.isCompletable && it.isCompleted }
}
