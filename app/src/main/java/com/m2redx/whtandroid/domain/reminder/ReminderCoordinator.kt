package com.m2redx.whtandroid.domain.reminder

import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.ReminderSettings
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.MedicineRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Shows the reminders that are due, and the summary of the day, and schedules the next one.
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
    private val medicineRepository: MedicineRepository,
    private val summaryReader: MorningSummaryReader,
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
        val now = clock.instant()
        val zone = ZoneId.systemDefault()
        val next = listOfNotNull(
            if (settings.isEnabled) {
                refreshReminders(settings, now, zone)
            } else {
                // Turning reminders on again must not bring up everything from the time they were off.
                history.setLastCheck(null)
                null
            },
            refreshSummary(settings.summaryAt, now.atZone(zone)),
        ).minByOrNull { it.at }
        if (next == null) scheduler.cancel() else scheduler.schedule(next.at, next.isAlarm)
    }

    private class NextMoment(val at: Instant, val isAlarm: Boolean)

    private suspend fun refreshReminders(settings: ReminderSettings, now: Instant, zone: ZoneId): NextMoment {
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

        val due = reminders.filter { (at, occurrence) ->
            // An event saved after its reminder time is one the user already knows about.
            at > missedSince && at <= now && at.toEpochMilli() >= occurrence.event.updatedAt
        }
        val medicines = if (due.any { (_, occurrence) -> occurrence.event.medicineId != null }) {
            medicineRepository.observeMedicines().first().associateBy { it.id }
        } else {
            emptyMap()
        }
        due.forEach { (_, occurrence) ->
            notifier.show(occurrence.copy(medicine = medicines[occurrence.event.medicineId]), occurrence.isAlarm(settings))
        }
        history.setLastCheck(now)

        val next = reminders.map { (at, _) -> at }.filter { it > now }.minOrNull()
        // With nothing to remind about soon, look again when the horizon is reached.
        if (next == null || next > horizon) return NextMoment(horizon, isAlarm = false)
        return NextMoment(next, isAlarm = reminders.any { (at, occurrence) -> at == next && occurrence.isAlarm(settings) })
    }

    /** Shows it once a day. @return when the next one is due, or null if the user wants none. */
    private suspend fun refreshSummary(time: LocalTime?, now: ZonedDateTime): NextMoment? {
        if (time == null) {
            if (history.lastSummary() != null) history.setLastSummary(null)
            return null
        }
        val today = now.toLocalDate()
        val due = today.atTime(time).atZone(now.zone)
        val last = history.lastSummary()
        if (now < due) {
            // From now on it counts as switched on, so today's is not taken for one that was missed before that.
            if (last == null || last > today) history.setLastSummary(today.minusDays(1))
            return NextMoment(due.toInstant(), isAlarm = false)
        }
        if (last != today) {
            // Not right after it is switched on, and not when the phone was off for most of the morning.
            if (last != null && now < due.plus(MAX_SUMMARY_DELAY)) {
                summaryReader.read(now).takeIf { !it.isEmpty }?.let(notifier::showSummary)
            }
            history.setLastSummary(today)
        }
        return NextMoment(today.plusDays(1).atTime(time).atZone(now.zone).toInstant(), isAlarm = false)
    }

    private fun EventOccurrence.isAlarm(settings: ReminderSettings) = event.ringsAsAlarm ?: settings.isAlarm

    private companion object {
        /** After this, a missed reminder is no longer useful. */
        val MAX_DELAY: Duration = Duration.ofDays(1)
        val MAX_SUMMARY_DELAY: Duration = Duration.ofHours(4)
        val LOOK_AHEAD: Duration = Duration.ofDays(7)
    }
}
