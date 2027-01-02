package com.m2redx.whtandroid.presentation.eventform

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.TurkishLocale
import com.m2redx.whtandroid.domain.model.DayRhythm
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.PetCare
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import com.m2redx.whtandroid.domain.repository.SuggestionRepository
import com.m2redx.whtandroid.domain.repository.Undo
import com.m2redx.whtandroid.domain.speech.SpokenPlan
import com.m2redx.whtandroid.domain.speech.readSpokenPlan
import com.m2redx.whtandroid.presentation.navigation.EventFormRoute
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EventFormUiState(
    /** Null while the event is being loaded. */
    val form: EventForm? = null,
    val isEditing: Boolean = false,
    /** A save or delete is running. */
    val isBusy: Boolean = false,
    val hasFailed: Boolean = false,
    /** Nobody named a time, so the one in the form is only a suggestion that the user should look at. */
    val isTimeSuggested: Boolean = false,
    /** What the form looked like when it was opened. */
    val initialForm: EventForm? = null,
    /** Set when there is nothing left to do here, so the screen can close. */
    val outcome: EventFormOutcome? = null,
) {
    /** Leaving now would lose something. */
    val hasChanges: Boolean
        get() = outcome == null && form != null && initialForm != null && !form.hasSameContentAs(initialForm)
}

sealed interface EventFormOutcome {

    /** @property isElsewhere it is on another day than the one the user came from. */
    data class Saved(val event: Event, val isNew: Boolean, val isElsewhere: Boolean) : EventFormOutcome

    data class Deleted(val undo: Undo) : EventFormOutcome

    /** The event no longer exists, for example because it was deleted from another screen. */
    data object Gone : EventFormOutcome
}

@HiltViewModel(assistedFactory = EventFormViewModel.Factory::class)
class EventFormViewModel @AssistedInject constructor(
    @Assisted route: EventFormRoute,
    private val eventRepository: EventRepository,
    private val settingsRepository: SettingsRepository,
    private val suggestionRepository: SuggestionRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventFormUiState(isEditing = route.eventId != null))
    val uiState: StateFlow<EventFormUiState> = _uiState.asStateFlow()

    private var existing: Event? = null

    /** To suggest a time outside of work. Nothing is known until it has been read. */
    private var rhythm = DayRhythm()
    private val suggestedDay = route.epochDay?.let(LocalDate::ofEpochDay)

    init {
        launchReportingFailure {
            rhythm = suggestionRepository.rhythm.first()
            _uiState.update { it.withSuggestionMoved() }
        }
        if (route.eventId == null) {
            val now = now()
            val spoken = if (route.isSpoken) {
                readSpokenPlan(route.title, now.toLocalDateTime(), suggestedDay)
            } else {
                SpokenPlan(route.title.trim())
            }
            val title = spoken.title.replaceFirstChar { it.titlecase(TurkishLocale) }
            val form = EventForm(
                title = title,
                category = if (route.petId == null) suggestCategory(title) else EventCategory.GENERAL,
                date = suggestedDate(),
                petId = route.petId,
                zone = now.zone,
            )
            val care = route.care?.let(PetCare::valueOf)
            val planned = if (care == null) form.withSchedule(spoken) else form.withScheduleFor(care)
            val mustSuggest = planned.startTime == null && !spoken.isAllDay
            open(if (mustSuggest) planned.withStartTime(suggestedTime(planned.date)) else planned)
            _uiState.update { it.copy(isTimeSuggested = mustSuggest) }
            launchReportingFailure {
                val settings = settingsRepository.reminders.first()
                updateForm {
                    it.copy(defaultReminder = settings.defaultMinutesBefore, defaultRings = settings.isAlarm)
                }
            }
        } else {
            launchReportingFailure {
                val event = eventRepository.getEvent(route.eventId)
                existing = event
                if (event == null) {
                    _uiState.update { it.copy(outcome = EventFormOutcome.Gone) }
                } else {
                    open(event.toForm().copy(defaultRings = settingsRepository.reminders.first().isAlarm))
                }
            }
        }
    }

    fun setForm(form: EventForm) = _uiState.update { it.copy(form = form) }

    fun setType(type: EventType) = updateForm { it.withType(type, today = suggestedDate()) }

    fun setDated(isDated: Boolean) = updateForm { it.withDate(if (isDated) suggestedDate() else null) }

    fun setAllDay(isAllDay: Boolean) = updateForm {
        it.withStartTime(if (isAllDay) null else suggestedTime(it.date))
    }

    fun save() {
        val form = _uiState.value.form ?: return
        if (!form.canSave) return
        finishAfter {
            val event = form.toEvent(existing, UUID.randomUUID().toString(), clock.instant())
            eventRepository.saveEvent(event)
            val earlierDate = existing.let { if (it == null) suggestedDate() else it.firstDate }
            EventFormOutcome.Saved(
                event = event,
                isNew = existing == null,
                isElsewhere = event.firstDate != null && event.firstDate != earlierDate,
            )
        }
    }

    fun delete() {
        val event = existing ?: return
        finishAfter { EventFormOutcome.Deleted(eventRepository.deleteEvent(event.id)) }
    }

    fun onFailureShown() = _uiState.update { it.copy(hasFailed = false) }

    private fun open(form: EventForm) = _uiState.update { it.copy(form = form, initialForm = form) }

    private fun updateForm(change: (EventForm) -> EventForm) =
        _uiState.update { state -> state.copy(form = state.form?.let(change)) }

    private fun finishAfter(action: suspend () -> EventFormOutcome) {
        // A double tap must not save twice.
        if (_uiState.value.isBusy || _uiState.value.outcome != null) return
        _uiState.update { it.copy(isBusy = true) }
        launchReportingFailure {
            val outcome = action()
            _uiState.update { it.copy(outcome = outcome) }
        }
    }

    private fun launchReportingFailure(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Event form operation failed", e)
                _uiState.update { it.copy(isBusy = false, hasFailed = true) }
            }
        }
    }

    private fun suggestedDate(): LocalDate = suggestedDay ?: now().toLocalDate()

    /** The next full hour today, and the morning of any other day; after work if that is during it. */
    private fun suggestedTime(day: LocalDate?): LocalTime {
        val now = now()
        val time = when {
            day != now.toLocalDate() -> LocalTime.of(9, 0)
            // The next full hour would be the start of this day, which is long over.
            now.hour == 23 -> LocalTime.of(23, 59)
            else -> now.toLocalTime().truncatedTo(ChronoUnit.HOURS).plusHours(1)
        }
        return if (day == null) time else rhythm.freeTime(day.dayOfWeek, time)
    }

    /** For a form that was opened before the working hours were known. Leaves a time alone that the user has changed. */
    private fun EventFormUiState.withSuggestionMoved(): EventFormUiState {
        if (!isTimeSuggested || form == null || form.startTime != initialForm?.startTime) return this
        val time = suggestedTime(form.date)
        return copy(form = form.withStartTime(time), initialForm = initialForm?.withStartTime(time))
    }

    private fun now(): ZonedDateTime = clock.instant().atZone(ZoneId.systemDefault())

    @AssistedFactory
    interface Factory {
        fun create(route: EventFormRoute): EventFormViewModel
    }

    private companion object {
        const val TAG = "EventFormViewModel"
    }
}
