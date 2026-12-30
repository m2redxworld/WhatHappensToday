package com.m2redx.whtandroid.data.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.text.halvesText
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.Medicine
import com.m2redx.whtandroid.domain.model.waterGlasses
import com.m2redx.whtandroid.domain.reminder.MorningSummary
import com.m2redx.whtandroid.domain.reminder.ReminderNotifier
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

class SystemReminderNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val clock: Clock,
) : ReminderNotifier {

    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    override fun show(occurrence: EventOccurrence, isAlarm: Boolean) {
        val wasShown = post(occurrence.tag, builder(occurrence, if (isAlarm) Channel.ALARM else Channel.NOTIFICATION), isAlarm)
        if (isAlarm && wasShown) sendLater(occurrence, ReminderAction.FALL_SILENT, RINGING_TIME)
    }

    override fun showSummary(summary: MorningSummary) {
        val resources = context.resources
        val sentences = listOfNotNull(
            summary.next?.let {
                val time = it.startAt!!.atZone(ZoneId.systemDefault()).toLocalTime().toTimeText()
                context.getString(R.string.summary_next, time, it.event.title)
            },
            summary.leftovers.takeIf { it > 0 }?.let { resources.getQuantityString(R.plurals.summary_leftovers, it, it) },
            summary.runningLow.takeIf { it.isNotEmpty() }?.let { medicines ->
                context.getString(R.string.summary_medicine, medicines.joinToString { it.name })
            },
        )
        val title = if (summary.plans > 0) {
            resources.getQuantityString(R.plurals.summary_plans, summary.plans, summary.plans)
        } else {
            context.getString(R.string.summary_no_plans)
        }
        val text = sentences.joinToString(" ")
        val builder = builder(Channel.SUMMARY)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        post(SUMMARY_TAG, builder, isAlarm = false)
    }

    override fun showExample() {
        val builder = builder(Channel.ALARM)
            .setContentTitle(context.getString(R.string.reminder_example))
            .setContentText(context.getString(R.string.reminder_example_body))
            .addAction(R.drawable.ic_close, context.getString(R.string.reminder_stop), intent(ReminderAction.STOP, EXAMPLE_TAG))
            .setTimeoutAfter(EXAMPLE_TIME.toMillis())
        post(EXAMPLE_TAG, builder, isAlarm = true)
    }

    fun snooze(occurrence: EventOccurrence) = sendLater(occurrence, ReminderAction.RING_AGAIN, SNOOZE_TIME)

    fun silence(occurrence: EventOccurrence) {
        post(occurrence.tag, builder(occurrence, Channel.NOTIFICATION).setSilent(true), isAlarm = false)
    }

    fun cancel(tag: String) = NotificationManagerCompat.from(context).cancel(tag, NOTIFICATION_ID)

    fun isShown(tag: String) = notificationManager.activeNotifications.any { it.tag == tag }

    /** @return false when notifications are blocked. */
    private fun post(tag: String, builder: NotificationCompat.Builder, isAlarm: Boolean): Boolean {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            // The settings screen tells the user that reminders are blocked.
            Log.w(TAG, "Reminder not shown: no notification permission")
            return false
        }
        val notification = builder.build()
        // Repeats the sound until the user reacts.
        if (isAlarm) notification.flags = notification.flags or Notification.FLAG_INSISTENT
        NotificationManagerCompat.from(context).notify(tag, NOTIFICATION_ID, notification)
        return true
    }

    private fun builder(channel: Channel): NotificationCompat.Builder {
        createChannel(channel)
        return NotificationCompat.Builder(context, channel.id)
            .setSmallIcon(R.drawable.ic_event)
            .setColor(ContextCompat.getColor(context, R.color.brand))
            .setCategory(if (channel == Channel.ALARM) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
    }

    private fun builder(occurrence: EventOccurrence, channel: Channel): NotificationCompat.Builder {
        val builder = builder(channel)
            .setContentTitle(occurrence.event.title)
            .setContentText(listOfNotNull(occurrence.timeText(), occurrence.medicine?.doseText()).joinToString(" · "))
        if (occurrence.event.type.isCompletable) {
            val label = if (occurrence.event.waterGlasses != null) R.string.reminder_drunk else R.string.reminder_done
            builder.addAction(R.drawable.ic_check, context.getString(label), intent(ReminderAction.DONE, occurrence))
        }
        if (channel == Channel.ALARM) {
            builder.addAction(R.drawable.ic_event, context.getString(R.string.reminder_snooze), intent(ReminderAction.SNOOZE, occurrence))
            builder.addAction(R.drawable.ic_close, context.getString(R.string.reminder_stop), intent(ReminderAction.STOP, occurrence))
        }
        return builder
    }

    private fun createChannel(channel: Channel) {
        val created = NotificationChannel(channel.id, context.getString(channel.title), channel.importance)
        if (channel == Channel.ALARM) {
            val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            // As an alarm it has its own volume, and is heard while the phone is on silent.
            created.setSound(sound, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
            created.enableVibration(true)
        }
        notificationManager.createNotificationChannel(created)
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

    /** How much and, once it is nearly used up, how long it still lasts. */
    private fun Medicine.doseText(): String {
        val pieces = context.getString(R.string.medicine_pieces, halvesText(halvesPerDose))
        val days = daysLeft
        return when {
            !isRunningLow || days == null -> pieces
            days == 0 -> "$pieces · ${context.getString(R.string.medicine_none_left)}"
            else -> "$pieces · ${context.getString(R.string.medicine_days_left, days)}"
        }
    }

    private val EventOccurrence.tag get() = "${event.id}@$scheduledDate"

    private fun intent(action: ReminderAction, occurrence: EventOccurrence) =
        intent(action, occurrence.tag, occurrence.event.id, occurrence.scheduledDate)

    private fun intent(
        action: ReminderAction,
        tag: String,
        eventId: String? = null,
        scheduledDate: LocalDate? = null,
    ): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java)
            .setAction(action.name)
            // Extras do not tell pending intents apart, the action and the data do.
            .setData(Uri.fromParts("reminder", tag, null))
            .putExtra(ReminderActionReceiver.EXTRA_TAG, tag)
            .putExtra(ReminderActionReceiver.EXTRA_EVENT_ID, eventId)
            .putExtra(ReminderActionReceiver.EXTRA_EPOCH_DAY, scheduledDate?.toEpochDay() ?: 0)
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun sendLater(occurrence: EventOccurrence, action: ReminderAction, delay: Duration) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val at = clock.millis() + delay.toMillis()
        val intent = intent(action, occurrence)
        val canBeExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        when {
            !canBeExact -> alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
            action == ReminderAction.RING_AGAIN ->
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(at, openAppIntent(context)), intent)
            else -> alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }

    /** The sound of a channel cannot be changed later, so each kind has its own. */
    private enum class Channel(
        val id: String,
        @param:StringRes val title: Int,
        val importance: Int = NotificationManager.IMPORTANCE_HIGH,
    ) {
        NOTIFICATION("reminders", R.string.reminder_channel),
        ALARM("alarms", R.string.reminder_alarm_channel),
        SUMMARY("summary", R.string.settings_summary, NotificationManager.IMPORTANCE_DEFAULT),
    }

    private companion object {
        const val NOTIFICATION_ID = 1
        const val TAG = "ReminderNotifier"
        const val EXAMPLE_TAG = "example"
        const val SUMMARY_TAG = "summary"
        val RINGING_TIME: Duration = Duration.ofMinutes(2)
        val SNOOZE_TIME: Duration = Duration.ofMinutes(10)
        val EXAMPLE_TIME: Duration = Duration.ofSeconds(30)
    }
}
