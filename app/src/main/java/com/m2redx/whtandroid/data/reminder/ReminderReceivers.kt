package com.m2redx.whtandroid.data.reminder

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.m2redx.whtandroid.core.di.ApplicationScope
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.reminder.ReminderCoordinator
import com.m2redx.whtandroid.domain.repository.EventRepository
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Called by the alarm, and by the system when alarms are lost or no longer right: after a restart, an app
 * update, or a change of clock or time zone. The response is the same every time.
 */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject lateinit var coordinator: ReminderCoordinator

    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    // The action does not matter: refreshing is harmless, and other apps cannot reach this receiver.
    @SuppressLint("UnsafeProtectedBroadcastReceiver")
    override fun onReceive(context: Context, intent: Intent) = runAsync(scope) { coordinator.refresh() }
}

/** The buttons on a reminder, and what follows from them later. */
@AndroidEntryPoint
class ReminderActionReceiver : BroadcastReceiver() {

    @Inject lateinit var eventRepository: EventRepository

    @Inject lateinit var notifier: SystemReminderNotifier

    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val action = ReminderAction.entries.find { it.name == intent.action } ?: return
        val eventId = intent.getStringExtra(EXTRA_EVENT_ID)
        val scheduledDate = LocalDate.ofEpochDay(intent.getLongExtra(EXTRA_EPOCH_DAY, 0))
        val tag = intent.getStringExtra(EXTRA_TAG) ?: return
        runAsync(scope) {
            when (action) {
                ReminderAction.STOP -> notifier.cancel(tag)
                ReminderAction.DONE -> {
                    // Null if the event has been deleted since.
                    eventId?.let { eventRepository.getEvent(it) }
                        ?.let { eventRepository.setCompleted(it, scheduledDate, isCompleted = true) }
                    notifier.cancel(tag)
                }
                ReminderAction.SNOOZE -> {
                    notifier.cancel(tag)
                    findOccurrence(eventId, scheduledDate)?.let(notifier::snooze)
                }
                ReminderAction.RING_AGAIN ->
                    findOccurrence(eventId, scheduledDate)?.let { notifier.show(it, isAlarm = true) }
                ReminderAction.FALL_SILENT ->
                    if (notifier.isShown(tag)) findOccurrence(eventId, scheduledDate)?.let(notifier::silence)
            }
        }
    }

    /** Null once it has been deleted, moved or completed. */
    private suspend fun findOccurrence(eventId: String?, scheduledDate: LocalDate): EventOccurrence? =
        eventRepository.observeOccurrences(scheduledDate.minusDays(1), scheduledDate.plusDays(1), ZoneId.systemDefault())
            .first()
            .find { it.event.id == eventId && it.scheduledDate == scheduledDate && !it.isCompleted }

    companion object {
        const val EXTRA_TAG = "tag"
        const val EXTRA_EVENT_ID = "eventId"
        const val EXTRA_EPOCH_DAY = "epochDay"
    }
}

/** Names are used as the action of an intent. */
enum class ReminderAction {
    DONE,
    STOP,
    SNOOZE,
    RING_AGAIN,

    /** Nobody reacts, so the reminder stays without ringing on. */
    FALL_SILENT,
}

/** Keeps the process alive until [block] is done; without this it may be stopped as soon as onReceive returns. */
private fun BroadcastReceiver.runAsync(scope: CoroutineScope, block: suspend () -> Unit) {
    val pendingResult = goAsync()
    scope.launch {
        try {
            block()
        } finally {
            pendingResult.finish()
        }
    }
}
