package com.m2redx.whtandroid.presentation.pet

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.Pet
import com.m2redx.whtandroid.domain.model.PetKind
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.PetRepository
import com.m2redx.whtandroid.presentation.navigation.PetRoute
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * @property today null when it is not planned for today, or cannot be ticked off.
 * @property lastDone the last day before today it was done, as far as the last weeks go.
 */
data class CareItem(val event: Event, val today: EventOccurrence?, val lastDone: LocalDate?)

data class PetUiState(
    /** Null once it has been removed. */
    val pet: Pet?,
    val cares: List<CareItem> = emptyList(),
    val today: LocalDate,
    val hasFailed: Boolean = false,
)

@HiltViewModel(assistedFactory = PetViewModel.Factory::class)
class PetViewModel @AssistedInject constructor(
    @Assisted route: PetRoute,
    private val petRepository: PetRepository,
    private val eventRepository: EventRepository,
    currentTime: CurrentTime,
) : ViewModel() {

    private val petId = route.petId
    private val hasFailed = MutableStateFlow(false)

    /** Null while loading. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<PetUiState?> = currentTime.minutes.map { it.toLocalDate() to it.zone }
        .distinctUntilChanged()
        .flatMapLatest { (today, zone) ->
            combine(
                petRepository.observePets(),
                petRepository.observeCares(petId),
                eventRepository.observeOccurrences(today.minusDays(DAYS_BACK), today, zone),
                hasFailed,
            ) { pets, cares, occurrences, hasFailed ->
                val byEvent = occurrences.filter { it.event.petId == petId }.groupBy { it.event.id }
                PetUiState(
                    pet = pets.find { it.id == petId },
                    cares = cares.map { event ->
                        val days = byEvent[event.id].orEmpty()
                        CareItem(
                            event = event,
                            today = days.find { it.date == today && event.type.isCompletable },
                            lastDone = days.filter { it.isCompleted && it.date < today }.maxOfOrNull { it.date },
                        )
                    },
                    today = today,
                    hasFailed = hasFailed,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(name: String, kind: PetKind) = launchReportingFailure { petRepository.savePet(Pet(petId, name, kind)) }

    fun remove() = launchReportingFailure { petRepository.removePet(petId) }

    fun setDone(occurrence: EventOccurrence, isDone: Boolean) = launchReportingFailure {
        eventRepository.setCompleted(occurrence.event, occurrence.scheduledDate, isDone)
    }

    fun onFailureShown() {
        hasFailed.value = false
    }

    private fun launchReportingFailure(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not change the pet", e)
                hasFailed.value = true
            }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(route: PetRoute): PetViewModel
    }

    private companion object {
        const val TAG = "PetViewModel"
        const val DAYS_BACK = 30L
    }
}
