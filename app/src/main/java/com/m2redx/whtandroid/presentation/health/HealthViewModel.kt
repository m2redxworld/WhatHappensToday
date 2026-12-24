package com.m2redx.whtandroid.presentation.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.health.DayWorkout
import com.m2redx.whtandroid.domain.health.WorkoutReader
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Workouts of the days from [from] to [to], both inclusive. */
data class LoadedWorkouts(
    val from: LocalDate,
    val to: LocalDate,
    private val byDate: Map<LocalDate, List<DayWorkout>>,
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

@HiltViewModel
class HealthViewModel @Inject constructor(
    private val workoutReader: WorkoutReader,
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

    fun selectDate(date: LocalDate) {
        pickedDate.value = date.takeIf { it != uiState.value?.today }
    }

    private companion object {
        const val DAYS_AROUND = 3L
    }
}
