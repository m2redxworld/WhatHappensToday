package com.m2redx.whtandroid.domain.reminder

import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.ReminderSettings
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import java.time.Clock
import java.time.Duration
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Shows the reminders that are due and schedules the next one.
 *
 * Only a single moment is scheduled at a time. Everything else is worked out again from the events when it
 * arrives, so there are no leftover alarms after an event is changed, completed or deleted.
 */
@Singleton
class ReminderCoordinator @Inject constructor(
    private val eventRepository: EventRepository,
    private val settingsRepository: SettingsRepository,
    private val scheduler: ReminderScheduler,
    private val notifier: ReminderNotifier,
    private val history: ReminderHistory,
    private val clock: Clock,
) {
    private val mutex = Mutex()

    /** Refreshes now and after every change to events or settings. Never returns. */
    suspend fun followChanges() {
        combine(eventRepository.observeChanges(), settingsRepository.reminders) { _, _ -> }
            .conflate()
            .collect { refresh() }
    }

    suspend fun refresh() = mutex.withLock {
        val settings = settingsRepository.reminders.first()
        if (!settings.isEnabled) {
            scheduler.cancel()
            // Turning reminders on again must not bring up everything from the time they were off.
            history.setLastCheck(null)
            return@withLock
        }

        val now = clock.instant()
        val zone = ZoneId.systemDefault()
        // Never in the future, which could happen after the clock has been set back.
        val lastCheck = minOf(history.lastCheck() ?: now, now)
        val missedSince = maxOf(lastCheck, now - MAX_DELAY)
        val horizon = now + LOOK_AHEAD

        val reminders = eventRepository.observeOccurrences(
            from = missedSince.atZone(zone).toLocalDate(),
            // Reminders can be up to a day before the event.
            to = horizon.atZone(zone).toLocalDate().plusDays(1),
            displayZone = zone,
        ).first()
            .filter { !it.isCompleted }
            .mapNotNull { occurrence -> occurrence.reminderAt(zone)?.let { it to occurrence } }

        reminders
            .filter { (at, occurrence) ->
                // An event saved after its reminder time is one the user already knows about.
                at > missedSince && at <= now && at.toEpochMilli() >= occurrence.event.updatedAt
            }
            .forEach { (_, occurrence) -> notifier.show(occurrence, occurrence.isAlarm(settings)) }
        history.setLastCheck(now)

        val next = reminders.map { (at, _) -> at }.filter { it > now }.minOrNull()
        // With nothing to remind about soon, look again when the horizon is reached.
        val isAlarm = reminders.any { (at, occurrence) -> at == next && occurrence.isAlarm(settings) }
        scheduler.schedule(minOf(next ?: horizon, horizon), isAlarm && next!! <= horizon)
    }

    private fun EventOccurrence.isAlarm(settings: ReminderSettings) = event.ringsAsAlarm ?: settings.isAlarm

    private companion object {
        /** After this, a missed reminder is no longer useful. */
        val MAX_DELAY: Duration = Duration.ofDays(1)
        val LOOK_AHEAD: Duration = Duration.ofDays(7)
    }
}
