package com.m2redx.whtandroid.domain.reminder

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.forecast
import com.m2redx.whtandroid.domain.repository.CycleRepository
import com.m2redx.whtandroid.domain.repository.EventRepository
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Keeps one plan before the next expected period, so that the usual reminders take care of the rest. */
class CycleReminder @Inject constructor(
    private val cycleRepository: CycleRepository,
    private val eventRepository: EventRepository,
) {
    /** Call after every change to the periods or the settings. */
    suspend fun refresh(now: ZonedDateTime) {
        val settings = cycleRepository.settings.first()
        val day = cycleRepository.observePeriods().first()
            .takeIf { settings.isOn && settings.reminds }
            ?.forecast(now.toLocalDate())
            ?.nextStart?.minusDays(DAYS_BEFORE)
        if (day == null || day <= now.toLocalDate()) {
            eventRepository.deleteEvent(EVENT_ID)
            return
        }
        val millis = now.toInstant().toEpochMilli()
        eventRepository.saveEvent(
            Event(
                id = EVENT_ID,
                // Others may see the screen, so it does not say more than needed.
                title = "Döngü hatırlatması",
                description = null,
                type = EventType.REMINDER,
                startAt = day.atStartOfDay(now.zone).toInstant().toEpochMilli(),
                endAt = null,
                isAllDay = true,
                timezone = now.zone.id,
                recurrenceRule = null,
                reminderMinutesBefore = 0,
                isCompleted = false,
                createdAt = millis,
                updatedAt = millis,
                ringsAsAlarm = false,
            ),
        )
    }

    companion object {
        const val EVENT_ID = "cycle-reminder"
        const val DAYS_BEFORE = 2L
    }
}
