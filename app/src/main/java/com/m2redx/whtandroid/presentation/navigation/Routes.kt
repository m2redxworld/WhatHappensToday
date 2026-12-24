package com.m2redx.whtandroid.presentation.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.domain.model.EventDay
import kotlinx.serialization.Serializable

// Full-screen destinations.
@Serializable
data object MainRoute

/** @property epochDay the day new events are for, or null for today. */
@Serializable
data class CaptureRoute(val epochDay: Long? = null)

@Serializable
data object SettingsRoute

/**
 * Edits the event with [eventId], or creates one starting from [title].
 *
 * @property epochDay the day to suggest for a new event, or null for today.
 */
@Serializable
data class EventFormRoute(val eventId: String? = null, val title: String = "", val epochDay: Long? = null)

/** @property epochDay the day of a recurring event; null for one-off events. See [EventDay]. */
@Serializable
data class ShoppingListRoute(val eventId: String, val epochDay: Long? = null)

fun EventDay.toShoppingListRoute() = ShoppingListRoute(eventId, date?.toEpochDay())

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
