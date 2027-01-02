package com.m2redx.whtandroid.presentation.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.dayFor
import java.time.LocalDate
import kotlinx.serialization.Serializable

// Full-screen destinations.
@Serializable
data object MainRoute

/**
 * @property epochDay the day new events are for, or null for today.
 * @property isTyping opens with the keyboard instead of the microphone.
 */
@Serializable
data class CaptureRoute(val epochDay: Long? = null, val isTyping: Boolean = false)

@Serializable
data object SearchRoute

@Serializable
data object SettingsRoute

@Serializable
data object ProfileRoute

@Serializable
data object WeekRoute

@Serializable
data object SharedListRoute

@Serializable
data object SuggestionRoute

@Serializable
data object CycleRoute

@Serializable
data object MedicineRoute

@Serializable
data object RhythmRoute

@Serializable
data object EmergencyCardRoute

/** How well a repeating event has been kept up. */
@Serializable
data class HabitRoute(val eventId: String)

@Serializable
data object IntroRoute

@Serializable
data class PetRoute(val petId: String)

/**
 * Edits the event with [eventId], or creates one starting from [title].
 *
 * @property epochDay the day to suggest for a new event, or null for today.
 * @property petId set when it was opened from a pet, and goes back there.
 * @property care name of the [PetCare][com.m2redx.whtandroid.domain.model.PetCare] to suggest a schedule for.
 * @property isSpoken whether [title] is a sentence that may also say when.
 */
@Serializable
data class EventFormRoute(
    val eventId: String? = null,
    val title: String = "",
    val epochDay: Long? = null,
    val petId: String? = null,
    val care: String? = null,
    val isSpoken: Boolean = false,
)

/** @property epochDay the day of a recurring event; null for one-off events. See [EventDay]. */
@Serializable
data class ShoppingListRoute(val eventId: String, val epochDay: Long? = null)

/**
 * @property epochDay as in [ShoppingListRoute].
 * @property isAdding opens with the list of exercises to choose from.
 */
@Serializable
data class WorkoutRoute(val eventId: String, val epochDay: Long? = null, val isAdding: Boolean = false)

/** @property meal name of a [Meal][com.m2redx.whtandroid.domain.model.Meal]. */
@Serializable
data class FoodPickerRoute(val epochDay: Long, val meal: String)

/** The screen with what the event holds on [scheduledDate], or null if it is just a title and a time. */
fun Event.contentRoute(scheduledDate: LocalDate?): Any? {
    val day = dayFor(scheduledDate)
    return when (category) {
        EventCategory.GENERAL -> null
        EventCategory.SHOPPING -> ShoppingListRoute(day.eventId, day.date?.toEpochDay())
        EventCategory.WORKOUT -> WorkoutRoute(day.eventId, day.date?.toEpochDay())
    }
}

// Tabs inside the main screen.
@Serializable
data object TodayTab

@Serializable
data object CalendarTab

@Serializable
data object HealthTab

@Serializable
data object FoodTab

enum class MainTab(
    val route: Any,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
) {
    TODAY(TodayTab, R.string.nav_today, R.drawable.ic_today),
    CALENDAR(CalendarTab, R.string.nav_calendar, R.drawable.ic_event),
    HEALTH(HealthTab, R.string.nav_health, R.drawable.ic_health),
    FOOD(FoodTab, R.string.food_title, R.drawable.ic_food),
}
