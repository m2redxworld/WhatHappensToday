package com.m2redx.whtandroid.presentation.calendar

import com.m2redx.whtandroid.presentation.EventItem
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

data class CalendarUiState(
    val today: LocalDate,
    val selectedDate: LocalDate,
    val now: LocalTime,
    /** Events of the selected day's month; null while they are being loaded. */
    val itemsByDate: Map<LocalDate, List<EventItem>>? = null,
    val updateFailed: Boolean = false,
) {
    /** The month on screen is always the one the selected day is in. */
    val month: YearMonth get() = YearMonth.from(selectedDate)
    val selectedItems: List<EventItem> get() = itemsOn(selectedDate)

    fun itemsOn(date: LocalDate): List<EventItem> = itemsByDate?.get(date).orEmpty()
}

/** Weeks from Monday to Sunday. Days outside the month are null. */
fun YearMonth.toWeeks(): List<List<LocalDate?>> {
    val leadingBlanks = atDay(1).dayOfWeek.value - DayOfWeek.MONDAY.value
    val cells = List(leadingBlanks) { null } + (1..lengthOfMonth()).map(::atDay)
    return cells.chunked(7) { week -> List(7) { week.getOrNull(it) } }
}
