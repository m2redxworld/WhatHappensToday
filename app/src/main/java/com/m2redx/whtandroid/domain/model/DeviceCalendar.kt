package com.m2redx.whtandroid.domain.model

/**
 * A calendar kept by the phone's own calendar app, for example of a Google account.
 *
 * @property account usually an e-mail address.
 * @property isOwn false for subscriptions such as public holidays and birthdays.
 */
data class DeviceCalendar(
    val id: Long,
    val name: String,
    val account: String,
    val isOwn: Boolean,
)

/** Which of the phone's calendars appear in the plan. */
data class CalendarSettings(
    /** Off until the user asks for it, because it needs access to personal data. */
    val isEnabled: Boolean = false,
    /** Null until the user picks calendars; then their own ones are included. */
    val selectedIds: Set<Long>? = null,
) {
    fun includes(calendar: DeviceCalendar): Boolean = selectedIds?.contains(calendar.id) ?: calendar.isOwn
}
