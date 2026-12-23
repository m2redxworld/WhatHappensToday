package com.m2redx.whtandroid.data.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.reminder.ReminderNotifier
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

class SystemReminderNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val clock: Clock,
) : ReminderNotifier {

    override fun show(occurrence: EventOccurrence) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            // The settings screen tells the user that reminders are blocked.
            Log.w(TAG, "Reminder not shown: no notification permission")
            return
        }

        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel),
                NotificationManager.IMPORTANCE_HIGH,
            ),
        )
        val tag = "${occurrence.event.id}@${occurrence.scheduledDate}"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_event)
            .setColor(ContextCompat.getColor(context, R.color.brand))
            .setContentTitle(occurrence.event.title)
            .setContentText(occurrence.timeText())
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
        if (occurrence.event.type.isCompletable) {
            notification.addAction(R.drawable.ic_check, context.getString(R.string.reminder_done), doneIntent(occurrence, tag))
        }
        NotificationManagerCompat.from(context).notify(tag, NOTIFICATION_ID, notification.build())
    }

    /** For example "Bugün, 14:00". */
    private fun EventOccurrence.timeText(): String {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(clock.withZone(zone))
        val day = when (date) {
            today -> context.getString(R.string.reminder_today)
            today.plusDays(1) -> context.getString(R.string.reminder_tomorrow)
            else -> date.toDayText()
        }
        val time = startAt?.atZone(zone)?.toLocalTime()?.toTimeText() ?: context.getString(R.string.event_all_day)
        return context.getString(R.string.reminder_time, day, time)
    }

    private fun openAppIntent(): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }

    private fun doneIntent(occurrence: EventOccurrence, tag: String): PendingIntent {
        val intent = Intent(context, ReminderDoneReceiver::class.java)
            // Extras do not tell pending intents apart, the data does.
            .setData(Uri.fromParts("reminder", tag, null))
            .putExtra(ReminderDoneReceiver.EXTRA_TAG, tag)
            .putExtra(ReminderDoneReceiver.EXTRA_EVENT_ID, occurrence.event.id)
            .putExtra(ReminderDoneReceiver.EXTRA_EPOCH_DAY, occurrence.scheduledDate.toEpochDay())
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "reminders"
        private const val TAG = "ReminderNotifier"
    }
}
