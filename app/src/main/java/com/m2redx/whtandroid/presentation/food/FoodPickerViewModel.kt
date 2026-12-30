package com.m2redx.whtandroid.presentation.food

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.TurkishLocale
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.FoodEntry
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.domain.model.frequentFoods
import com.m2redx.whtandroid.domain.repository.FoodRepository
import com.m2redx.whtandroid.presentation.navigation.FoodPickerRoute
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FoodPickerUiState(
    val meal: Meal,
    /** What the meal has so far. */
    val entries: List<FoodEntry> = emptyList(),
    /** Eaten before, most recent first. */
    val usedFoods: List<Food> = emptyList(),
    /** Those that are often part of this meal. */
    val frequentFoods: List<Food> = emptyList(),
    val hasFailed: Boolean = false,
)

@HiltViewModel(assistedFactory = FoodPickerViewModel.Factory::class)
class FoodPickerViewModel @AssistedInject constructor(
    @Assisted route: FoodPickerRoute,
    private val foodRepository: FoodRepository,
) : ViewModel() {

    private val date = LocalDate.ofEpochDay(route.epochDay)
    private val meal = Meal.valueOf(route.meal)
    private val hasFailed = MutableStateFlow(false)

    /** Null while loading. */
    val uiState: StateFlow<FoodPickerUiState?> = combine(
        foodRepository.observeEntries(date, date).map { entries -> entries.filter { it.meal == meal } },
        foodRepository.observeUsedFoods(),
        foodRepository.observeEntries(date.minusDays(HABIT_DAYS), date)
            .map { entries -> entries.filter { it.meal == meal }.frequentFoods() },
        hasFailed,
    ) { entries, usedFoods, frequentFoods, hasFailed ->
        FoodPickerUiState(meal, entries, usedFoods, frequentFoods, hasFailed)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** @param onAdded called once it is stored. */
    fun add(food: Food, halfPortions: Int, onAdded: () -> Unit = {}) {
        if (food.name.isBlank()) return
        val named = food.copy(name = food.name.trim().replaceFirstChar { it.titlecase(TurkishLocale) })
        viewModelScope.launch {
            try {
                foodRepository.addEntry(date, meal, named, halfPortions)
                onAdded()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not add the food", e)
                hasFailed.value = true
            }
        }
    }

    fun onFailureShown() {
        hasFailed.value = false
    }

    @AssistedFactory
    interface Factory {
        fun create(route: FoodPickerRoute): FoodPickerViewModel
    }

    private companion object {
        const val HABIT_DAYS = 60L
        const val TAG = "FoodPickerViewModel"
    }
}
