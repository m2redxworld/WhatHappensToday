package com.m2redx.whtandroid.presentation.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.m2redx.whtandroid.R
import kotlinx.serialization.Serializable

// Full-screen destinations.
@Serializable
data object MainRoute

@Serializable
data object CaptureRoute

@Serializable
data object SettingsRoute

/** Edits the event with [eventId], or creates one starting from [title]. */
@Serializable
data class EventFormRoute(val eventId: String? = null, val title: String = "")

// Tabs inside the main screen.
@Serializable
data object TodayTab

@Serializable
data object CalendarTab

enum class MainTab(
    val route: Any,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
) {
    TODAY(TodayTab, R.string.nav_today, R.drawable.ic_today),
    CALENDAR(CalendarTab, R.string.nav_calendar, R.drawable.ic_event),
}
