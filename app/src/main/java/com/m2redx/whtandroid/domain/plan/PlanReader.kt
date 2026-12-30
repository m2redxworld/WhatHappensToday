package com.m2redx.whtandroid.domain.plan

import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.dayFor
import com.m2redx.whtandroid.domain.repository.DeviceCalendarRepository
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.MedicineRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import com.m2redx.whtandroid.domain.repository.ShoppingRepository
import com.m2redx.whtandroid.domain.repository.WorkoutRepository
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/**
 * Everything on the user's plan: their own events with the state of their lists and workouts and, if they want, the meetings
 * in the phone's calendars.
 */
class PlanReader @Inject constructor(
    private val eventRepository: EventRepository,
    private val calendarRepository: DeviceCalendarRepository,
    private val settingsRepository: SettingsRepository,
    private val shoppingRepository: ShoppingRepository,
    private val workoutRepository: WorkoutRepository,
    private val medicineRepository: MedicineRepository,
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
        val own = combine(
            eventRepository.observeOccurrences(from, to, displayZone),
            shoppingRepository.observeProgress(),
            workoutRepository.observeExerciseCounts(),
            eventRepository.observeCompletedDays(),
            medicineRepository.observeMedicines(),
        ) { occurrences, progress, exerciseCounts, completedDays, medicines ->
            val medicinesById = medicines.associateBy { it.id }
            occurrences.map {
                val day = it.event.dayFor(it.scheduledDate)
                it.copy(
                    listProgress = progress[day],
                    exerciseCount = exerciseCounts[day] ?: 0,
                    streak = it.event.streakOn(it.scheduledDate, completedDays[it.event.id].orEmpty()),
                    medicine = medicinesById[it.event.medicineId],
                )
            }
        }
        return combine(own, meetings) { own, others ->
            if (others.isEmpty()) own else (own + others).sortedWith(EventOccurrence.DisplayOrder)
        }
    }
}
