package com.m2redx.whtandroid.data.reminder

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.m2redx.whtandroid.core.di.ApplicationScope
import com.m2redx.whtandroid.domain.reminder.ReminderCoordinator
import com.m2redx.whtandroid.domain.repository.EventRepository
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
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

/** The "done" button on a reminder. */
@AndroidEntryPoint
class ReminderDoneReceiver : BroadcastReceiver() {

    @Inject lateinit var eventRepository: EventRepository

    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getStringExtra(EXTRA_EVENT_ID) ?: return
        val scheduledDate = LocalDate.ofEpochDay(intent.getLongExtra(EXTRA_EPOCH_DAY, 0))
        val tag = intent.getStringExtra(EXTRA_TAG)
        runAsync(scope) {
            // Null if the event has been deleted since.
            eventRepository.getEvent(eventId)?.let { eventRepository.setCompleted(it, scheduledDate, isCompleted = true) }
            NotificationManagerCompat.from(context).cancel(tag, SystemReminderNotifier.NOTIFICATION_ID)
        }
    }

    companion object {
        const val EXTRA_TAG = "tag"
        const val EXTRA_EVENT_ID = "eventId"
        const val EXTRA_EPOCH_DAY = "epochDay"
    }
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
