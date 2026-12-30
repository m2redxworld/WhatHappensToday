package com.m2redx.whtandroid.data.workout

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.data.reminder.openAppIntent
import com.m2redx.whtandroid.domain.workout.RestAlarm
import com.m2redx.whtandroid.domain.workout.RestTimer
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject

class AndroidRestAlarm @Inject constructor(@param:ApplicationContext private val context: Context) : RestAlarm {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val pendingIntent: PendingIntent
        get() = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, RestReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    override fun set(at: Instant) {
        NotificationManagerCompat.from(context).cancel(TAG, NOTIFICATION_ID)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
            // Others may be held back for minutes while the screen is off, which is longer than the rest itself.
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(at.toEpochMilli(), openAppIntent(context)), pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilli(), pendingIntent)
        }
    }

    override fun cancel() = alarmManager.cancel(pendingIntent)

    /** Vibrates, and leaves a silent notification for a minute. */
    fun ring() {
        vibrate()
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val channel = NotificationChannel(TAG, context.getString(R.string.rest_channel), NotificationManager.IMPORTANCE_DEFAULT)
        channel.setSound(null, null)
        val notifications = NotificationManagerCompat.from(context)
        notifications.createNotificationChannel(channel)
        val notification = NotificationCompat.Builder(context, TAG)
            .setSmallIcon(R.drawable.ic_event)
            .setColor(ContextCompat.getColor(context, R.color.brand))
            .setContentTitle(context.getString(R.string.rest_over))
            .setContentText(context.getString(R.string.rest_over_body))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setTimeoutAfter(SHOWN_MILLIS)
            .build()
        notifications.notify(TAG, NOTIFICATION_ID, notification)
    }

    /** As an alarm, because other vibrations are not allowed while the app is closed. */
    private fun vibrate() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }
        val effect = VibrationEffect.createWaveform(Pattern, -1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
        }
    }

    private companion object {
        /** Also the ID of the channel. */
        const val TAG = "rest"
        const val NOTIFICATION_ID = 1
        const val SHOWN_MILLIS = 60_000L

        /** Milliseconds off and on, in turns. */
        val Pattern = longArrayOf(0, 400, 200, 400, 200, 600)
    }
}

/** Called when the rest is over. */
@AndroidEntryPoint
class RestReceiver : BroadcastReceiver() {

    @Inject lateinit var timer: RestTimer
    @Inject lateinit var alarm: AndroidRestAlarm

    override fun onReceive(context: Context, intent: Intent) {
        timer.onEnded()
        alarm.ring()
    }
}
