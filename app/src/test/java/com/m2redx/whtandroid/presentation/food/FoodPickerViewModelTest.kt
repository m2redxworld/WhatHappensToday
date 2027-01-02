package com.m2redx.whtandroid.presentation.food

import com.m2redx.whtandroid.core.text.halvesText
import com.m2redx.whtandroid.domain.food.conflictWith
import com.m2redx.whtandroid.domain.model.Diet
import com.m2redx.whtandroid.domain.model.EatingHabits
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.domain.model.NutritionGoal
import com.m2redx.whtandroid.domain.model.PersonalDetails
import com.m2redx.whtandroid.presentation.navigation.FoodPickerRoute
import com.m2redx.whtandroid.testing.FakeFoodRepository
import com.m2redx.whtandroid.testing.FakeProfileRepository
import com.m2redx.whtandroid.testing.FakeSettingsRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FoodPickerViewModelTest {

    private val today = LocalDate.of(2026, 12, 24)
    private val food = FakeFoodRepository()
    private val profile = FakeProfileRepository()
    private val settings = FakeSettingsRepository()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `adds to its own meal and day`() = runTest {
        food.addEntry(today, Meal.LUNCH, Food("Ayran", calories = 75), halfPortions = 2)
        val viewModel = FoodPickerViewModel(FoodPickerRoute(today.toEpochDay(), Meal.DINNER.name), food, profile, settings)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }

        var added = 0
        viewModel.add(Food("  ızgara köfte "), halfPortions = 3) { added++ }
        viewModel.add(Food("  "), halfPortions = 2)

        val state = viewModel.uiState.value!!
        val entry = state.entries.single()
        assertEquals(Triple(today, Meal.DINNER, "Izgara köfte"), Triple(entry.date, entry.meal, entry.food.name))
        assertEquals(listOf("Izgara köfte", "Ayran"), state.usedFoods.map { it.name })

        food.fails = true
        viewModel.add(Food("Çay"), halfPortions = 2) { added++ }
        assertTrue(viewModel.uiState.value!!.hasFailed)
        assertEquals(1, added)
    }

    @Test
    fun `suitable foods follow the habits and what is left of the goal`() = runTest {
        val viewModel = FoodPickerViewModel(FoodPickerRoute(today.toEpochDay(), Meal.DINNER.name), food, profile, settings)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }
        fun suitable() = viewModel.uiState.value!!.suitableFoods
        assertTrue(suitable().isEmpty())

        val vegan = EatingHabits(Diet.VEGAN)
        profile.setDetails(PersonalDetails(eating = vegan))
        settings.setNutritionGoal(NutritionGoal(calories = 2_000))
        assertEquals(4, suitable().size)
        assertTrue(suitable().all { vegan.conflictWith(it.name) == null })

        // Eaten at another meal of the same day.
        food.addEntry(today, Meal.LUNCH, Food("Mantı", calories = 1_750), halfPortions = 2)
        assertTrue(suitable().all { it.calories!! <= 250 })
        food.addEntry(today, Meal.LUNCH, Food("Mantı", calories = 1_750), halfPortions = 2)
        assertTrue(suitable().isEmpty())
    }

    @Test
    fun `portions are written with a comma`() {
        assertEquals(listOf("0,5", "1", "1,5", "10"), listOf(1, 2, 3, 20).map(::halvesText))
    }
}
