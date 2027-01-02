package com.m2redx.whtandroid.presentation.food

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.TurkishLocale
import com.m2redx.whtandroid.domain.food.suitableFoods
import com.m2redx.whtandroid.domain.model.EatingHabits
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.FoodEntry
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.domain.model.NutritionGoal
import com.m2redx.whtandroid.domain.model.calorieTotal
import com.m2redx.whtandroid.domain.model.frequentFoods
import com.m2redx.whtandroid.domain.model.macroTotal
import com.m2redx.whtandroid.domain.repository.FoodRepository
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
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
    val habits: EatingHabits = EatingHabits(),
    /** From the fixed list, for those who told what they eat or aim for. */
    val suitableFoods: List<Food> = emptyList(),
)

@HiltViewModel(assistedFactory = FoodPickerViewModel.Factory::class)
class FoodPickerViewModel @AssistedInject constructor(
    @Assisted route: FoodPickerRoute,
    private val foodRepository: FoodRepository,
    profileRepository: ProfileRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val date = LocalDate.ofEpochDay(route.epochDay)
    private val meal = Meal.valueOf(route.meal)
    private val hasFailed = MutableStateFlow(false)

    /** Null while loading. */
    val uiState: StateFlow<FoodPickerUiState?> = combine(
        foodRepository.observeEntries(date, date),
        foodRepository.observeUsedFoods(),
        foodRepository.observeEntries(date.minusDays(HABIT_DAYS), date)
            .map { entries -> entries.filter { it.meal == meal }.frequentFoods() },
        combine(profileRepository.details, settingsRepository.nutritionGoal, ::Pair),
        hasFailed,
    ) { eaten, usedFoods, frequentFoods, (details, goal), hasFailed ->
        val left = NutritionGoal(
            calories = goal.calories?.minus(eaten.calorieTotal().calories),
            protein = goal.protein?.minus(eaten.macroTotal().grams.protein),
        )
        FoodPickerUiState(
            meal = meal,
            entries = eaten.filter { it.meal == meal },
            usedFoods = usedFoods,
            frequentFoods = frequentFoods,
            hasFailed = hasFailed,
            habits = details.eating,
            suitableFoods = suitableFoods(meal, details.eating, left, date),
        )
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
