package com.m2redx.whtandroid.presentation.health

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.health.DayWorkout
import com.m2redx.whtandroid.domain.health.WorkoutReader
import com.m2redx.whtandroid.domain.model.BasalMetabolism
import com.m2redx.whtandroid.domain.model.BodyGoal
import com.m2redx.whtandroid.domain.model.StepsAccess
import com.m2redx.whtandroid.domain.model.WeightEntry
import com.m2redx.whtandroid.domain.model.basalMetabolism
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import com.m2redx.whtandroid.domain.repository.StepRepository
import com.m2redx.whtandroid.domain.repository.WeightRepository
import com.m2redx.whtandroid.presentation.steps.StepsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Workouts of the days from [from] to [to], both inclusive. */
data class LoadedWorkouts(
    val from: LocalDate,
    val to: LocalDate,
    private val byDate: Map<LocalDate, List<DayWorkout>> = emptyMap(),
) {
    /** Null for a day that is not loaded. */
    operator fun get(date: LocalDate): List<DayWorkout>? = if (date in from..to) byDate[date].orEmpty() else null
}

data class HealthUiState(
    val today: LocalDate,
    val selectedDate: LocalDate,
    val workouts: LoadedWorkouts,
    val zone: ZoneId,
)

/** All workouts from [from] to [to], both inclusive. */
data class WorkoutHistory(val from: LocalDate, val to: LocalDate, val workouts: List<DayWorkout>) {
    val days: Int get() = (ChronoUnit.DAYS.between(from, to) + 1).toInt()
}

@HiltViewModel
class HealthViewModel @Inject constructor(
    private val workoutReader: WorkoutReader,
    private val stepRepository: StepRepository,
    profileRepository: ProfileRepository,
    private val weightRepository: WeightRepository,
    currentTime: CurrentTime,
) : ViewModel() {

    /** Null follows today, so the screen moves along at midnight. */
    private val pickedDate = MutableStateFlow<LocalDate?>(null)

    private val today = currentTime.minutes.map { it.toLocalDate() to it.zone }.distinctUntilChanged()

    /** Null until the first days have been loaded. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HealthUiState?> = combine(today, pickedDate) { (today, zone), picked ->
        Triple(today, zone, picked ?: today)
    }.flatMapLatest { (today, zone, date) ->
        // A few days on either side, so that swiping does not have to wait.
        val from = date.minusDays(DAYS_AROUND)
        val to = date.plusDays(DAYS_AROUND)
        workoutReader.observeWorkouts(from, to, zone).map { workouts ->
            HealthUiState(today, date, LoadedWorkouts(from, to, workouts.groupBy { it.occurrence.date }), zone)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The last weeks up to today, whichever day is on screen. Null while loading. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val history: StateFlow<WorkoutHistory?> = today.flatMapLatest { (today, zone) ->
        val from = today.minusDays(HISTORY_DAYS - 1)
        workoutReader.observeWorkouts(from, today, zone).map { WorkoutHistory(from, today, it) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Null while loading. */
    val basal: StateFlow<BasalMetabolism?> = combine(profileRepository.body, today) { body, (today, _) ->
        body.basalMetabolism(today)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Null while loading. */
    val weights: StateFlow<List<WeightEntry>?> =
        weightRepository.observeWeights().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val goal: StateFlow<BodyGoal> = profileRepository.details.map { it.goal }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BodyGoal())

    private val _hasWeightFailed = MutableStateFlow(false)
    val hasWeightFailed: StateFlow<Boolean> = _hasWeightFailed.asStateFlow()

    /** @param kilograms null removes the weight of that day. */
    fun setWeight(date: LocalDate, kilograms: Double?) {
        viewModelScope.launch {
            try {
                if (kilograms == null) {
                    weightRepository.removeWeight(date)
                } else {
                    weightRepository.setWeight(date, kilograms)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not change the weight", e)
                _hasWeightFailed.value = true
            }
        }
    }

    fun onWeightFailureShown() {
        _hasWeightFailed.value = false
    }

    /** Changes when the steps have to be read again at once. */
    private val stepsRequests = MutableStateFlow(0)
    private val wasStepsRefused = MutableStateFlow(false)

    /** The last weeks up to today, read again every minute while someone looks. Null while loading. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val steps: StateFlow<StepsUiState?> = combine(currentTime.minutes, stepsRequests) { now, _ -> now.toLocalDate() }
        .mapLatest(::readSteps)
        .combine(wasStepsRefused) { steps, wasRefused -> steps.copy(wasRefused = wasRefused) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private suspend fun readSteps(today: LocalDate): StepsUiState = try {
        val access = stepRepository.getAccess()
        val isAllowed = access == StepsAccess.ALLOWED
        StepsUiState(
            access = access,
            byDate = if (isAllowed) stepRepository.getSteps(today.minusDays(HISTORY_DAYS - 1), today) else emptyMap(),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Could not read the steps", e)
        StepsUiState(StepsAccess.ALLOWED, hasFailed = true)
    }

    /** Access can change in the settings while the app is in the background. */
    fun refreshSteps() = stepsRequests.update { it + 1 }

    fun onStepsAnswer(isAllowed: Boolean) {
        wasStepsRefused.value = !isAllowed
        refreshSteps()
    }

    fun selectDate(date: LocalDate) {
        pickedDate.value = date.takeIf { it != uiState.value?.today }
    }

    private companion object {
        const val TAG = "HealthViewModel"
        const val DAYS_AROUND = 3L
        const val HISTORY_DAYS = 30L
    }
}
