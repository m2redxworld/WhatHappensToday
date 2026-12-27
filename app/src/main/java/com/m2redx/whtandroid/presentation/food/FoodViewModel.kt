package com.m2redx.whtandroid.presentation.food

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.model.FoodEntry
import com.m2redx.whtandroid.domain.model.Macros
import com.m2redx.whtandroid.domain.repository.FoodRepository
import com.m2redx.whtandroid.domain.repository.SuggestionRepository
import com.m2redx.whtandroid.domain.repository.WaterRepository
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

/** What was eaten on the days from [from] to [to], both inclusive. */
data class LoadedFood(
    val from: LocalDate,
    val to: LocalDate,
    private val byDate: Map<LocalDate, List<FoodEntry>> = emptyMap(),
) {
    /** Null for a day that is not loaded. */
    operator fun get(date: LocalDate): List<FoodEntry>? = if (date in from..to) byDate[date].orEmpty() else null
}

data class FoodUiState(
    val today: LocalDate,
    val selectedDate: LocalDate,
    val days: LoadedFood,
    val hasFailed: Boolean = false,
    /** Glasses by day, for the same days as [days] and the week before each. */
    val water: Map<LocalDate, Int> = emptyMap(),
    val waterGoal: Int? = null,
)

@HiltViewModel
class FoodViewModel @Inject constructor(
    private val foodRepository: FoodRepository,
    private val waterRepository: WaterRepository,
    private val suggestionRepository: SuggestionRepository,
    currentTime: CurrentTime,
) : ViewModel() {

    /** Null follows today, so the screen moves along at midnight. */
    private val pickedDate = MutableStateFlow<LocalDate?>(null)

    private val hasFailed = MutableStateFlow(false)

    private val today = currentTime.minutes.map { it.toLocalDate() }.distinctUntilChanged()

    /** Null until the first days have been loaded. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<FoodUiState?> = combine(today, pickedDate) { today, picked -> today to (picked ?: today) }
        .flatMapLatest { (today, date) ->
            // A few days on either side, so that swiping does not have to wait.
            val from = date.minusDays(DAYS_AROUND)
            val to = date.plusDays(DAYS_AROUND)
            combine(
                foodRepository.observeEntries(from, to),
                waterRepository.observeGlasses(from.minusDays(DAYS_IN_CHART - 1), to),
                suggestionRepository.rhythm.map { it.waterGlasses }.distinctUntilChanged(),
                hasFailed,
            ) { food, water, waterGoal, hasFailed ->
                FoodUiState(today, date, LoadedFood(from, to, food.groupBy { it.date }), hasFailed, water, waterGoal)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectDate(date: LocalDate) {
        pickedDate.value = date.takeIf { it != uiState.value?.today }
    }

    fun update(id: Long, calories: Int?, macros: Macros?, halfPortions: Int) =
        launchReportingFailure { foodRepository.updateEntry(id, calories, macros, halfPortions) }

    fun remove(id: Long) = launchReportingFailure { foodRepository.removeEntry(id) }

    /** @param glasses negative to take away. */
    fun addWater(date: LocalDate, glasses: Int) = launchReportingFailure { waterRepository.addGlasses(date, glasses) }

    fun setWaterGoal(glasses: Int?) = launchReportingFailure { suggestionRepository.setWaterGoal(glasses) }

    fun onFailureShown() {
        hasFailed.value = false
    }

    private fun launchReportingFailure(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not change the food or water", e)
                hasFailed.value = true
            }
        }
    }

    private companion object {
        const val TAG = "FoodViewModel"
        const val DAYS_AROUND = 3L
    }
}
