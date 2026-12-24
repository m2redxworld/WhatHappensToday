package com.m2redx.whtandroid.presentation.calendar

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.plan.PlanReader
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.toItem
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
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
class CalendarViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    private val planReader: PlanReader,
    currentTime: CurrentTime,
) : ViewModel() {

    /** Null follows today, so the selection moves along at midnight. */
    private val pickedDate = MutableStateFlow<LocalDate?>(null)
    private val updateFailed = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val loadedMonth = combine(currentTime.minutes, pickedDate) { now, picked ->
        YearMonth.from(picked ?: now.toLocalDate()) to now.zone
    }
        .distinctUntilChanged()
        .flatMapLatest { (month, zone) ->
            planReader.observeOccurrences(from = month.atDay(1), to = month.atEndOfMonth(), displayZone = zone)
                .map { occurrences -> occurrences.groupBy({ it.date }, { it.toItem(zone) }) }
                .map { LoadedMonth(month, it) }
        }

    /** Null until the first month has been loaded. */
    val uiState: StateFlow<CalendarUiState?> = combine(
        currentTime.minutes,
        pickedDate,
        loadedMonth,
        updateFailed,
    ) { now, picked, loaded, updateFailed ->
        val today = now.toLocalDate()
        val selectedDate = picked ?: today
        CalendarUiState(
            today = today,
            selectedDate = selectedDate,
            now = now.toLocalTime(),
            // After changing months, the previous month's events are here until the new ones arrive.
            itemsByDate = loaded.itemsByDate.takeIf { loaded.month == YearMonth.from(selectedDate) },
            updateFailed = updateFailed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectDate(date: LocalDate) {
        pickedDate.value = date.takeIf { it != uiState.value?.today }
    }

    fun showPreviousMonth() = showMonth { it.minusMonths(1) }

    fun showNextMonth() = showMonth { it.plusMonths(1) }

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

    /** Selects today in the current month, and the first day in any other. */
    private fun showMonth(change: (YearMonth) -> YearMonth) {
        val today = uiState.value?.today ?: return
        val month = change(YearMonth.from(pickedDate.value ?: today))
        selectDate(if (month == YearMonth.from(today)) today else month.atDay(1))
    }

    private class LoadedMonth(val month: YearMonth, val itemsByDate: Map<LocalDate, List<EventItem>>)

    private companion object {
        const val TAG = "CalendarViewModel"
    }
}
