package com.m2redx.whtandroid.domain.search

import com.m2redx.whtandroid.domain.matchesSearch
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventDay
import java.time.LocalDate

/** @property contents names of what is on the list or in the workout of a day. */
data class SearchSource(val events: List<Event>, val contents: Map<EventDay, List<String>>)

/**
 * @property date null for tasks without a date. For a recurring event the next day it takes place, or the day whose
 *   list or workout was found.
 * @property isSeries whether it stands for a recurring event as a whole.
 * @property contents what was found on the list or in the workout.
 */
data class SearchResult(
    val event: Event,
    val date: LocalDate?,
    val isSeries: Boolean,
    val contents: List<String> = emptyList(),
) {
    /** Unique within the results. */
    val key: String get() = "${event.id}@${if (isSeries) "series" else date}"
}

/**
 * @property upcoming from today on, the nearest first, then those without a date.
 * @property past the latest first.
 */
data class SearchResults(val upcoming: List<SearchResult>, val past: List<SearchResult>) {
    val isEmpty: Boolean get() = upcoming.isEmpty() && past.isEmpty()
}

/** Finds plans in which every word of [query] begins a word of the title or the note, or of one name on its list. */
fun SearchSource.search(query: String, today: LocalDate): SearchResults {
    val words = query.split(' ').filter { it.isNotBlank() }
    if (words.isEmpty()) return SearchResults(emptyList(), emptyList())

    val contentsByEvent = contents.entries.groupBy { it.key.eventId }
    val results = events.flatMap { event ->
        val found = contentsByEvent[event.id].orEmpty()
            .map { (day, names) -> day.date to names.filter { name -> words.all(name::matchesSearch) }.distinct() }
            .filter { (_, names) -> names.isNotEmpty() }
        val isNamed = words.all { event.title.matchesSearch(it) || event.description?.matchesSearch(it) == true }
        val rule = event.recurrence
        val firstDate = event.firstDate
        if (rule == null || firstDate == null) {
            val names = found.flatMap { (_, names) -> names }
            if (isNamed || names.isNotEmpty()) listOf(SearchResult(event, firstDate, isSeries = false, names)) else emptyList()
        } else {
            val series = SearchResult(event, rule.firstFrom(maxOf(firstDate, today)), isSeries = true).takeIf { isNamed }
            listOfNotNull(series) + found.map { (date, names) -> SearchResult(event, date, isSeries = false, names) }
        }
    }
    val (past, upcoming) = results.partition { it.date != null && it.date < today }
    return SearchResults(
        upcoming = upcoming.sortedWith(compareBy(nullsLast<LocalDate>()) { it.date }),
        past = past.sortedByDescending { it.date },
    )
}
