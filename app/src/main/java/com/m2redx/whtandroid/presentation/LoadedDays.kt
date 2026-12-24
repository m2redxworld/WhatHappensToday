package com.m2redx.whtandroid.presentation

import com.m2redx.whtandroid.domain.plan.PlanReader
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The plan of the days from [from] to [to], both inclusive. */
data class LoadedDays(
    val from: LocalDate,
    val to: LocalDate,
    private val itemsByDate: Map<LocalDate, List<EventItem>>,
) {
    /** Null for a day that is not loaded, which is not the same as a day without plans. */
    operator fun get(date: LocalDate): List<EventItem>? =
        if (date in from..to) itemsByDate[date].orEmpty() else null
}

fun PlanReader.observeDays(from: LocalDate, to: LocalDate, displayZone: ZoneId): Flow<LoadedDays> =
    observeOccurrences(from, to, displayZone).map { occurrences ->
        LoadedDays(from, to, occurrences.groupBy({ it.date }, { it.toItem(displayZone) }))
    }
