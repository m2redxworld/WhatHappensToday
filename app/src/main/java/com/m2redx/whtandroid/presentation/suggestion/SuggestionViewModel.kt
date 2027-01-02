package com.m2redx.whtandroid.presentation.suggestion

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.model.DayRhythm
import com.m2redx.whtandroid.domain.model.StepsAccess
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.PetRepository
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import com.m2redx.whtandroid.domain.repository.StepRepository
import com.m2redx.whtandroid.domain.repository.SuggestionRepository
import com.m2redx.whtandroid.domain.repository.WeightRepository
import com.m2redx.whtandroid.domain.suggestion.HABIT_DAYS
import com.m2redx.whtandroid.domain.suggestion.Suggestion
import com.m2redx.whtandroid.domain.suggestion.SuggestionSource
import com.m2redx.whtandroid.domain.suggestion.suggest
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SuggestionUiState(
    val rhythm: DayRhythm,
    val suggestions: List<Suggestion>,
    val hasDismissed: Boolean = false,
    val hasFailed: Boolean = false,
)

@HiltViewModel
class SuggestionViewModel @Inject constructor(
    private val suggestionRepository: SuggestionRepository,
    private val eventRepository: EventRepository,
    private val stepRepository: StepRepository,
    petRepository: PetRepository,
    weightRepository: WeightRepository,
    profileRepository: ProfileRepository,
    private val currentTime: CurrentTime,
) : ViewModel() {

    private val hasFailed = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val source = currentTime.minutes.map { it.toLocalDate() to it.zone }.distinctUntilChanged()
        .flatMapLatest { (today, zone) ->
            combine(
                eventRepository.observeOccurrences(today.minusDays(HABIT_DAYS), today.plusDays(7), zone),
                suggestionRepository.rhythm,
                petRepository.observePets(),
                combine(weightRepository.observeWeights(), profileRepository.details, ::Pair),
                flow { emit(readSteps(today)) },
            ) { occurrences, rhythm, pets, (weights, details), steps ->
                SuggestionSource(today, occurrences, rhythm, pets, weights, steps, details.goal)
            }
        }

    /** Null while loading. */
    val uiState: StateFlow<SuggestionUiState?> = combine(
        source,
        suggestionRepository.accepted,
        suggestionRepository.dismissed,
        hasFailed,
    ) { source, accepted, dismissed, hasFailed ->
        SuggestionUiState(
            rhythm = source.rhythm,
            suggestions = source.suggest().filter { it.key !in accepted && it.key !in dismissed },
            hasDismissed = dismissed.isNotEmpty(),
            hasFailed = hasFailed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setRhythm(rhythm: DayRhythm) = launchReportingFailure { suggestionRepository.setRhythm(rhythm) }

    /** Puts it on the plan. */
    fun accept(suggestion: Suggestion) = launchReportingFailure {
        suggestion.toEvents(currentTime.minutes.first()).forEach { eventRepository.saveEvent(it) }
        suggestionRepository.accept(suggestion.key)
    }

    fun dismiss(suggestion: Suggestion) = launchReportingFailure { suggestionRepository.dismiss(suggestion.key) }

    fun restoreDismissed() = launchReportingFailure { suggestionRepository.restoreDismissed() }

    fun onFailureShown() {
        hasFailed.value = false
    }

    private suspend fun readSteps(today: LocalDate): Map<LocalDate, Long> = try {
        val isAllowed = stepRepository.getAccess() == StepsAccess.ALLOWED
        if (isAllowed) stepRepository.getSteps(today.minusDays(7), today) else emptyMap()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Could not read the steps", e)
        emptyMap()
    }

    private fun launchReportingFailure(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not save the answer", e)
                hasFailed.value = true
            }
        }
    }

    private companion object {
        const val TAG = "SuggestionViewModel"
    }
}
