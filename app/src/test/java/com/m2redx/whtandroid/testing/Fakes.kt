package com.m2redx.whtandroid.testing

import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.model.CalendarSettings
import com.m2redx.whtandroid.domain.model.DeviceCalendar
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.GoogleAccount
import com.m2redx.whtandroid.domain.model.ListProgress
import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.domain.model.ReminderSettings
import com.m2redx.whtandroid.domain.model.ShoppingItem
import com.m2redx.whtandroid.domain.model.ThemePreference
import com.m2redx.whtandroid.domain.recurrence.OccurrenceCalculator
import com.m2redx.whtandroid.domain.repository.DeviceCalendarRepository
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import com.m2redx.whtandroid.domain.repository.ShoppingRepository
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeSettingsRepository : SettingsRepository {
    override val theme = MutableStateFlow(ThemePreference.SYSTEM)
    override val reminders = MutableStateFlow(ReminderSettings())

    override suspend fun setTheme(theme: ThemePreference) {
        this.theme.value = theme
    }

    override suspend fun setReminders(settings: ReminderSettings) {
        reminders.value = settings
    }

    override val calendar = MutableStateFlow(CalendarSettings())

    override suspend fun setCalendar(settings: CalendarSettings) {
        calendar.value = settings
    }
}

class FakeProfileRepository : ProfileRepository {
    override val profile = MutableStateFlow<Profile?>(null)

    override suspend fun connect(account: GoogleAccount) {
        profile.value = Profile(account.name ?: account.email, account.firstName, account.email, photoPath = null)
    }

    override suspend fun disconnect() {
        profile.value = null
    }
}

class FakeDeviceCalendarRepository : DeviceCalendarRepository {
    val meetings = MutableStateFlow(emptyList<EventOccurrence>())

    override suspend fun getCalendars() = emptyList<DeviceCalendar>()

    override fun observeMeetings(from: LocalDate, to: LocalDate, displayZone: ZoneId, settings: CalendarSettings) =
        meetings.map { all -> all.filter { it.date in from..to } }
}

class FakeCurrentTime(now: ZonedDateTime) : CurrentTime {
    override val minutes = MutableStateFlow(now)
}

/** Handles one-off events only; recurring completions are covered by the repository's own tests. */
class FakeEventRepository : EventRepository {
    val events = MutableStateFlow(emptyList<Event>())
    private val calculator = OccurrenceCalculator()

    override fun observeOccurrences(
        from: LocalDate,
        to: LocalDate,
        displayZone: ZoneId,
    ): Flow<List<EventOccurrence>> =
        events.map { all -> all.flatMap { calculator.occurrencesBetween(it, from, to, displayZone) } }

    override fun observeUndatedEvents() = events.map { all -> all.filter { it.startAt == null } }

    override fun observeChanges() = events.map { }

    override suspend fun getEvent(id: String) = events.value.find { it.id == id }

    override suspend fun saveEvent(event: Event) = events.update { all -> all.filter { it.id != event.id } + event }

    override suspend fun deleteEvent(id: String) = events.update { all -> all.filter { it.id != id } }

    override suspend fun setCompleted(event: Event, scheduledDate: LocalDate?, isCompleted: Boolean) =
        events.update { all -> all.map { if (it.id == event.id) it.copy(isCompleted = isCompleted) else it } }
}

/** Adds without looking for duplicates; that is covered by the repository's own tests. */
class FakeShoppingRepository : ShoppingRepository {
    val lists = MutableStateFlow(emptyMap<EventDay, List<ShoppingItem>>())
    val leftovers = MutableStateFlow(emptyList<ShoppingItem>())
    val frequent = MutableStateFlow(emptyList<String>())

    override fun observeItems(day: EventDay) = lists.map { it[day].orEmpty() }

    override fun observeLeftovers(day: EventDay) = leftovers

    override fun observeProgress() = lists.map { all ->
        all.mapValues { (_, items) -> ListProgress(items.count { it.isChecked }, items.size) }
    }

    override fun observeFrequentProducts() = frequent

    override suspend fun addItem(day: EventDay, name: String, quantity: String?) = lists.update { all ->
        val items = all[day].orEmpty()
        all + (day to items + ShoppingItem("$name-${items.size}", name, quantity, isChecked = false))
    }

    override suspend fun updateItem(item: ShoppingItem) = lists.update { all ->
        all.mapValues { (_, items) -> items.map { if (it.id == item.id) item else it } }
    }

    override suspend fun removeItem(id: String) = lists.update { all ->
        all.mapValues { (_, items) -> items.filter { it.id != id } }
    }

    override suspend fun moveItems(ids: List<String>, day: EventDay) {
        val moved = leftovers.value.filter { it.id in ids }
        leftovers.update { it - moved.toSet() }
        lists.update { it + (day to it[day].orEmpty() + moved) }
    }
}
