package com.m2redx.whtandroid.presentation.cycle

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.model.CycleForecast
import com.m2redx.whtandroid.domain.model.Period
import com.m2redx.whtandroid.domain.model.forecast
import com.m2redx.whtandroid.domain.reminder.CycleReminder
import com.m2redx.whtandroid.domain.repository.CycleRepository
import com.m2redx.whtandroid.domain.repository.CycleSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** @property periods newest first. */
data class CycleUiState(
    val today: LocalDate,
    val settings: CycleSettings,
    val periods: List<Period> = emptyList(),
    val hasFailed: Boolean = false,
) {
    val forecast: CycleForecast? get() = periods.forecast(today)

    val ongoing: Period? get() = periods.firstOrNull()?.takeIf { it.isOngoing(today) }

    /** Whether [period] can be saved in place of [replaced]. */
    fun canSave(period: Period, replaced: Period?): Boolean =
        period.start <= today && (period.end == null || period.end in period.start..today) &&
            periods.none { it != replaced && it.overlaps(period) }
}

@HiltViewModel
class CycleViewModel @Inject constructor(
    private val cycleRepository: CycleRepository,
    private val cycleReminder: CycleReminder,
    private val currentTime: CurrentTime,
) : ViewModel() {

    private val hasFailed = MutableStateFlow(false)

    /** Null while loading. */
    val uiState: StateFlow<CycleUiState?> = combine(
        currentTime.minutes.map { it.toLocalDate() }.distinctUntilChanged(),
        cycleRepository.settings,
        cycleRepository.observePeriods(),
        hasFailed,
        ::CycleUiState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setSettings(settings: CycleSettings) = change { cycleRepository.setSettings(settings) }

    fun savePeriod(period: Period, replaced: Period?) = change { cycleRepository.savePeriod(period, replaced) }

    fun removePeriod(period: Period) = change { cycleRepository.removePeriod(period) }

    fun removeAll() = change { cycleRepository.removeAll() }

    fun onFailureShown() {
        hasFailed.value = false
    }

    private fun change(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                cycleReminder.refresh(currentTime.minutes.first())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not save the change", e)
                hasFailed.value = true
            }
        }
    }

    private companion object {
        const val TAG = "CycleViewModel"
    }
}
