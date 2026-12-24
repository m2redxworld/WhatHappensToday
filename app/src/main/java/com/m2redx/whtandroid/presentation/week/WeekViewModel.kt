package com.m2redx.whtandroid.presentation.week

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.health.WeekReader
import com.m2redx.whtandroid.domain.health.WeekSummary
import com.m2redx.whtandroid.domain.model.StepsAccess
import com.m2redx.whtandroid.domain.repository.StepRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** @property isCurrent the week is still going on, so there is no later one to show. */
data class WeekUiState(val summary: WeekSummary, val isCurrent: Boolean)

@HiltViewModel
class WeekViewModel @Inject constructor(
    private val weekReader: WeekReader,
    private val stepRepository: StepRepository,
    currentTime: CurrentTime,
) : ViewModel() {

    private val weeksBack = MutableStateFlow(0L)

    /** Null while loading. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<WeekUiState?> = combine(
        currentTime.minutes.map { it.toLocalDate() to it.zone }.distinctUntilChanged(),
        weeksBack,
        ::Pair,
    ).flatMapLatest { (day, weeksBack) ->
        val (today, zone) = day
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(weeksBack)
        val steps = flow { emit(readSteps(monday.minusWeeks(1), minOf(monday.plusDays(6), today))) }
        weekReader.observeWeek(monday, today, zone, steps).map { WeekUiState(it, isCurrent = weeksBack == 0L) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun showPrevious() = weeksBack.update { it + 1 }

    fun showNext() = weeksBack.update { maxOf(0, it - 1) }

    /** Empty when the steps cannot be read; the rest of the week is shown all the same. */
    private suspend fun readSteps(from: LocalDate, to: LocalDate): Map<LocalDate, Long> = try {
        if (stepRepository.getAccess() == StepsAccess.ALLOWED) stepRepository.getSteps(from, to) else emptyMap()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Could not read the steps", e)
        emptyMap()
    }

    private companion object {
        const val TAG = "WeekViewModel"
    }
}
