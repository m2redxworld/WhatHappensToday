package com.m2redx.whtandroid.presentation.widget

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.time.LocalDate

/** What a touch on the widget asks the app to open. */
sealed interface WidgetLink {

    data object Today : WidgetLink

    /** @property date the day to add to, or null for today. */
    data class Capture(val isTyping: Boolean, val date: LocalDate? = null) : WidgetLink

    data class Plan(val eventId: String, val scheduledDate: LocalDate) : WidgetLink

    fun toIntent(context: Context): Intent {
        val intent = Intent(Intent.ACTION_VIEW)
            .setComponent(ComponentName(context, ENTRY))
            // Goes to the app that is already open instead of starting it a second time.
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val uri = Uri.Builder().scheme(SCHEME)
        when (this) {
            Today -> uri.authority(TODAY)
            is Capture -> {
                uri.authority(if (isTyping) TYPE else SPEAK)
                date?.let { uri.appendPath(it.toEpochDay().toString()) }
            }
            is Plan -> uri.authority(PLAN).appendPath(eventId).appendPath(scheduledDate.toEpochDay().toString())
        }
        // As data and not as extras, because only data tells pending intents apart.
        return intent.setData(uri.build())
    }

    companion object {
        /** An alias of the main activity that other apps cannot open, so that only the widget can ask for something. */
        private const val ENTRY = "com.m2redx.whtandroid.WidgetEntry"
        private const val SCHEME = "wht"
        private const val TODAY = "today"
        private const val SPEAK = "speak"
        private const val TYPE = "type"
        private const val PLAN = "plan"

        /** Null when [intent] does not come from the widget. */
        fun from(intent: Intent): WidgetLink? {
            if (intent.component?.className != ENTRY) return null
            // Opening the app from the list of recent apps repeats the intent it was started with.
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
            val uri = intent.data ?: return null
            return when (uri.authority) {
                TODAY -> Today
                SPEAK, TYPE -> Capture(
                    isTyping = uri.authority == TYPE,
                    date = uri.lastPathSegment?.toLongOrNull()?.let(LocalDate::ofEpochDay),
                )
                PLAN -> {
                    val (eventId, epochDay) = uri.pathSegments.takeIf { it.size == 2 } ?: return null
                    Plan(eventId, LocalDate.ofEpochDay(epochDay.toLongOrNull() ?: return null))
                }
                else -> null
            }
        }
    }
}
