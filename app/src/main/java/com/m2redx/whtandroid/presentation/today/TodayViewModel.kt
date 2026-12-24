package com.m2redx.whtandroid.presentation.today

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.plan.PlanReader
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.toItem
import com.m2redx.whtandroid.presentation.toUndatedItem
import dagger.hilt.android.lifecycle.HiltViewModel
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
    profileRepository: ProfileRepository,
    currentTime: CurrentTime,
) : ViewModel() {

    private val updateFailed = MutableStateFlow(false)

    /** Reloads when the day or the device's time zone changes while the screen is open. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val todaysPlan = currentTime.minutes
        .map { it.toLocalDate() to it.zone }
        .distinctUntilChanged()
        .flatMapLatest { (date, zone) ->
            planReader.observeOccurrences(from = date, to = date, displayZone = zone)
                .map { occurrences -> date to occurrences.map { it.toItem(zone) } }
        }

    val uiState: StateFlow<TodayUiState> = combine(
        todaysPlan,
        eventRepository.observeUndatedEvents(),
        currentTime.minutes,
        updateFailed,
        profileRepository.profile,
    ) { (date, items), undatedEvents, now, updateFailed, profile ->
        TodayUiState(
            isLoading = false,
            date = date,
            now = now.toLocalTime(),
            items = items,
            undatedItems = undatedEvents.map { it.toUndatedItem() },
            nextItem = items.firstOrNull { item ->
                !item.isCompleted && item.startTime != null && item.startTime > now.toLocalTime()
            },
            updateFailed = updateFailed,
            profile = profile,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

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
    }
}
