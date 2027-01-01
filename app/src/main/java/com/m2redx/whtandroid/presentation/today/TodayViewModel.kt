package com.m2redx.whtandroid.presentation.today

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.model.dayFor
import com.m2redx.whtandroid.domain.plan.LEFTOVER_DAYS
import com.m2redx.whtandroid.domain.plan.PlanReader
import com.m2redx.whtandroid.domain.plan.isLeftover
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import com.m2redx.whtandroid.domain.repository.SharedListRepository
import com.m2redx.whtandroid.domain.repository.ShoppingRepository
import com.m2redx.whtandroid.domain.repository.WorkoutRepository
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.observeDays
import com.m2redx.whtandroid.presentation.toItem
import com.m2redx.whtandroid.presentation.toUndatedItem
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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    private val planReader: PlanReader,
    shoppingRepository: ShoppingRepository,
    workoutRepository: WorkoutRepository,
    profileRepository: ProfileRepository,
    sharedListRepository: SharedListRepository,
    currentTime: CurrentTime,
) : ViewModel() {

    private val updateFailed = MutableStateFlow(false)

    /** Null follows today, so the screen moves along at midnight. */
    private val pickedDate = MutableStateFlow<LocalDate?>(null)

    /** The day on screen with a few on either side, so that swiping does not have to wait. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val days = combine(currentTime.minutes, pickedDate) { now, picked ->
        (picked ?: now.toLocalDate()) to now.zone
    }
        .distinctUntilChanged()
        .flatMapLatest { (date, zone) ->
            planReader.observeDays(date.minusDays(DAYS_AROUND), date.plusDays(DAYS_AROUND), zone)
        }

    private val undatedItems = combine(
        eventRepository.observeUndatedEvents(),
        shoppingRepository.observeProgress(),
        workoutRepository.observeExerciseCounts(),
    ) { events, progress, exerciseCounts ->
        events.map {
            val day = it.dayFor(scheduledDate = null)
            it.toUndatedItem(progress[day], exerciseCounts[day] ?: 0)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val leftovers = currentTime.minutes
        .map { it.toLocalDate() to it.zone }
        .distinctUntilChanged()
        .flatMapLatest { (today, zone) ->
            eventRepository.observeOccurrences(today.minusDays(LEFTOVER_DAYS), today.minusDays(1), zone).map { occurrences ->
                occurrences.filter { it.isLeftover }
                    .map { it.toItem(zone) }
                    .sortedByDescending { it.scheduledDate }
            }
        }

    private val plan = combine(days, undatedItems, leftovers, ::Triple)

    /** Null until the first days have been loaded. */
    val uiState: StateFlow<TodayUiState?> = combine(
        currentTime.minutes,
        pickedDate,
        plan,
        updateFailed,
        profileRepository.profile,
    ) { now, picked, (days, undatedItems, leftovers), updateFailed, profile ->
        TodayUiState(
            today = now.toLocalDate(),
            now = now.toLocalTime(),
            selectedDate = picked ?: now.toLocalDate(),
            days = days,
            undatedItems = undatedItems,
            leftovers = leftovers,
            updateFailed = updateFailed,
            profile = profile,
            hasSharedList = sharedListRepository.isAvailable,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectDate(date: LocalDate) {
        pickedDate.value = date.takeIf { it != uiState.value?.today }
    }

    fun setCompleted(item: EventItem, isCompleted: Boolean) {
        viewModelScope.launch {
            try {
                eventRepository.setCompleted(item.event, item.scheduledDate, isCompleted)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not update completion", e)
                updateFailed.value = true
            }
        }
    }

    fun onUpdateFailureShown() {
        updateFailed.value = false
    }

    private companion object {
        const val TAG = "TodayViewModel"
        const val DAYS_AROUND = 3L
    }
}
