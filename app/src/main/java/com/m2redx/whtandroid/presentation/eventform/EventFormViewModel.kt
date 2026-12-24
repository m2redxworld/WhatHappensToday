package com.m2redx.whtandroid.presentation.eventform

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.TurkishLocale
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.PetCare
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import com.m2redx.whtandroid.domain.speech.SpokenPlan
import com.m2redx.whtandroid.domain.speech.readSpokenPlan
import com.m2redx.whtandroid.presentation.navigation.EventFormRoute
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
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
    /** The event was saved or deleted, so the screen can close. */
    val isFinished: Boolean = false,
    /** Set when a new event was saved. */
    val created: Event? = null,
)

@HiltViewModel(assistedFactory = EventFormViewModel.Factory::class)
class EventFormViewModel @AssistedInject constructor(
    @Assisted route: EventFormRoute,
    private val eventRepository: EventRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventFormUiState(isEditing = route.eventId != null))
    val uiState: StateFlow<EventFormUiState> = _uiState.asStateFlow()

    private var existing: Event? = null
    private val suggestedDay = route.epochDay?.let(LocalDate::ofEpochDay)

    init {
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
            _uiState.update { it.copy(form = if (care == null) form.withSchedule(spoken) else form.withScheduleFor(care)) }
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
                // The event is gone, for example deleted from another screen.
                val form = event?.toForm()?.copy(defaultRings = settingsRepository.reminders.first().isAlarm)
                _uiState.update { it.copy(form = form, isFinished = event == null) }
            }
        }
    }

    fun setForm(form: EventForm) = _uiState.update { it.copy(form = form) }

    fun setType(type: EventType) = updateForm { it.withType(type, today = suggestedDate()) }

    fun setDated(isDated: Boolean) = updateForm { it.withDate(if (isDated) suggestedDate() else null) }

    fun setAllDay(isAllDay: Boolean) = updateForm {
        val nextHour = now().toLocalTime().truncatedTo(ChronoUnit.HOURS).plusHours(1)
        it.withStartTime(if (isAllDay) null else nextHour)
    }

    fun save() {
        val form = _uiState.value.form ?: return
        if (!form.canSave) return
        finishAfter {
            val event = form.toEvent(existing, UUID.randomUUID().toString(), clock.instant())
            eventRepository.saveEvent(event)
            if (existing == null) _uiState.update { it.copy(created = event) }
        }
    }

    fun delete() {
        val event = existing ?: return
        finishAfter { eventRepository.deleteEvent(event.id) }
    }

    fun onFailureShown() = _uiState.update { it.copy(hasFailed = false) }

    private fun updateForm(change: (EventForm) -> EventForm) =
        _uiState.update { state -> state.copy(form = state.form?.let(change)) }

    private fun finishAfter(action: suspend () -> Unit) {
        // A double tap must not save twice.
        if (_uiState.value.isBusy || _uiState.value.isFinished) return
        _uiState.update { it.copy(isBusy = true) }
        launchReportingFailure {
            action()
            _uiState.update { it.copy(isFinished = true) }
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

    private fun now(): ZonedDateTime = clock.instant().atZone(ZoneId.systemDefault())

    @AssistedFactory
    interface Factory {
        fun create(route: EventFormRoute): EventFormViewModel
    }

    private companion object {
        const val TAG = "EventFormViewModel"
    }
}
