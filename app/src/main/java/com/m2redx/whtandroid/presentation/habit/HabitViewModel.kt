package com.m2redx.whtandroid.presentation.habit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.plan.Habit
import com.m2redx.whtandroid.domain.plan.toHabit
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.presentation.navigation.HabitRoute
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class HabitUiState(val event: Event, val habit: Habit, val today: LocalDate, val month: YearMonth) {

    val canGoBack: Boolean get() = habit.due.firstOrNull()?.let { YearMonth.from(it) < month } == true
    val canGoForward: Boolean get() = month < YearMonth.from(today)
}

@HiltViewModel(assistedFactory = HabitViewModel.Factory::class)
class HabitViewModel @AssistedInject constructor(
    @Assisted route: HabitRoute,
    eventRepository: EventRepository,
    currentTime: CurrentTime,
) : ViewModel() {

    /** Null for this month. */
    private val pickedMonth = MutableStateFlow<YearMonth?>(null)

    /** Null while loading, and when it no longer repeats. */
    val uiState: StateFlow<HabitUiState?> = combine(
        flow { emit(eventRepository.getEvent(route.eventId)) },
        eventRepository.observeCompletedDays().map { it[route.eventId].orEmpty() }.distinctUntilChanged(),
        currentTime.minutes.map { it.toLocalDate() }.distinctUntilChanged(),
        pickedMonth,
    ) { event, completed, today, month ->
        event?.toHabit(completed, today)?.let { HabitUiState(event, it, today, month ?: YearMonth.from(today)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun moveMonths(months: Long) {
        val state = uiState.value ?: return
        pickedMonth.value = state.month.plusMonths(months)
    }

    @AssistedFactory
    interface Factory {
        fun create(route: HabitRoute): HabitViewModel
    }
}
