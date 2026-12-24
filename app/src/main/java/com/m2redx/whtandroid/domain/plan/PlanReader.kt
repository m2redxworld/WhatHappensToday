package com.m2redx.whtandroid.domain.plan

import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.repository.DeviceCalendarRepository
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/** Everything on the user's plan: their own events and, if they want, the meetings in the phone's calendars. */
class PlanReader @Inject constructor(
    private val eventRepository: EventRepository,
    private val calendarRepository: DeviceCalendarRepository,
    private val settingsRepository: SettingsRepository,
) {
    /** Same range and order as [EventRepository.observeOccurrences]. */
    fun observeOccurrences(from: LocalDate, to: LocalDate, displayZone: ZoneId): Flow<List<EventOccurrence>> {
        @OptIn(ExperimentalCoroutinesApi::class)
        val meetings = settingsRepository.calendar.flatMapLatest { settings ->
            if (settings.isEnabled) {
                calendarRepository.observeMeetings(from, to, displayZone, settings)
            } else {
                flowOf(emptyList())
            }
        }
        return combine(eventRepository.observeOccurrences(from, to, displayZone), meetings) { own, others ->
            if (others.isEmpty()) own else (own + others).sortedWith(EventOccurrence.DisplayOrder)
        }
    }
}
