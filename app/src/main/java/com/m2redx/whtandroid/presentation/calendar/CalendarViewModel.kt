package com.m2redx.whtandroid.presentation.calendar

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.model.toCycleDays
import com.m2redx.whtandroid.domain.plan.PlanReader
import com.m2redx.whtandroid.domain.repository.CycleRepository
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.observeDays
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    private val planReader: PlanReader,
    cycleRepository: CycleRepository,
    currentTime: CurrentTime,
) : ViewModel() {

    /** Null follows today, so the selection moves along at midnight. */
    private val pickedDate = MutableStateFlow<LocalDate?>(null)
    private val updateFailed = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val days = combine(currentTime.minutes, pickedDate) { now, picked ->
        YearMonth.from(picked ?: now.toLocalDate()) to now.zone
    }
        .distinctUntilChanged()
        .flatMapLatest { (month, zone) ->
            // The day before and after are one swipe away.
            planReader.observeDays(month.atDay(1).minusDays(1), month.atEndOfMonth().plusDays(1), zone)
        }

    private val periods = combine(cycleRepository.settings, cycleRepository.observePeriods()) { settings, periods ->
        if (settings.isOn) periods else emptyList()
    }

    /** Null until the first month has been loaded. */
    val uiState: StateFlow<CalendarUiState?> = combine(
        currentTime.minutes,
        pickedDate,
        days,
        updateFailed,
        periods,
    ) { now, picked, days, updateFailed, periods ->
        val today = now.toLocalDate()
        CalendarUiState(
            today = today,
            selectedDate = picked ?: today,
            now = now.toLocalTime(),
            days = days,
            updateFailed = updateFailed,
            cycleDays = periods.toCycleDays(today),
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

    private companion object {
        const val TAG = "CalendarViewModel"
    }
}
