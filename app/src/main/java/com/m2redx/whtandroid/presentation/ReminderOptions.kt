package com.m2redx.whtandroid.presentation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.m2redx.whtandroid.R

/** Minutes before the start; null is no reminder. */
val TimedReminderOptions: List<Int?> = listOf(null, 0, 5, 15, 30, 60, 24 * 60)

/** Minutes before the fixed reminder time of all-day events. */
val AllDayReminderOptions: List<Int?> = listOf(null, 0, 24 * 60)

@Composable
internal fun reminderLabel(minutesBefore: Int?, isAllDay: Boolean = false): String = when {
    minutesBefore == null -> stringResource(R.string.reminder_none)
    minutesBefore == 0 -> stringResource(if (isAllDay) R.string.reminder_same_day else R.string.reminder_at_start)
    minutesBefore % (24 * 60) == 0 -> stringResource(R.string.reminder_days_before, minutesBefore / (24 * 60))
    minutesBefore % 60 == 0 -> stringResource(R.string.reminder_hours_before, minutesBefore / 60)
    else -> stringResource(R.string.reminder_minutes_before, minutesBefore)
}

/** Before Android 13 no permission is needed. */
internal fun Context.mustAskToNotify() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
