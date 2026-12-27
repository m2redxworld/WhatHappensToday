package com.m2redx.whtandroid.presentation.widget

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import com.m2redx.whtandroid.core.di.ApplicationScope
import com.m2redx.whtandroid.domain.plan.DayAgendaReader
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch

/** Keeps the widgets on the home screen up to date. */
class WidgetUpdater @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val agendaReader: DayAgendaReader,
    private val settingsRepository: SettingsRepository,
) {
    /** Never returns. Only sees changes while the app is running, but nothing else changes the plan. */
    suspend fun followChanges() {
        combine(agendaReader.observe(), settingsRepository.theme, ::Pair)
            .conflate()
            .collect { TodayWidget().updateAll(context) }
    }

    /** A few minutes late at most, but waits until the phone is awake: nobody looks at a widget before that. */
    fun updateAt(moment: Instant) {
        val intent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, WidgetTimeReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        context.getSystemService(AlarmManager::class.java)
            .setWindow(AlarmManager.RTC, moment.toEpochMilli(), LONGEST_DELAY.toMillis(), intent)
    }

    private companion object {
        /** The shortest that Android allows without an exact alarm. */
        val LONGEST_DELAY: Duration = Duration.ofMinutes(10)
    }
}

/** Called when time has made the widget out of date, and when the clock or the time zone was changed. */
@AndroidEntryPoint
class WidgetTimeReceiver : BroadcastReceiver() {

    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    // The action does not matter: updating is harmless, and other apps cannot reach this receiver.
    @SuppressLint("UnsafeProtectedBroadcastReceiver")
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        scope.launch {
            try {
                TodayWidget().updateAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
