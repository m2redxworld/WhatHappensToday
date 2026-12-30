package com.m2redx.whtandroid.presentation.food

import com.m2redx.whtandroid.domain.model.CalorieTotal
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.domain.model.NutritionGoal
import com.m2redx.whtandroid.domain.model.calorieTotal
import com.m2redx.whtandroid.testing.FakeCurrentTime
import com.m2redx.whtandroid.testing.FakeFoodRepository
import com.m2redx.whtandroid.testing.FakeProfileRepository
import com.m2redx.whtandroid.testing.FakeSettingsRepository
import com.m2redx.whtandroid.testing.FakeSuggestionRepository
import com.m2redx.whtandroid.testing.FakeWaterRepository
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FoodViewModelTest {

    private val today = LocalDate.of(2026, 12, 24)
    private val time = FakeCurrentTime(today.atTime(12, 0).atZone(ZoneId.of("Europe/Istanbul")))
    private val food = FakeFoodRepository()
    private val water = FakeWaterRepository()
    private val suggestions = FakeSuggestionRepository()
    private val settings = FakeSettingsRepository()
    private val profile = FakeProfileRepository()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `food is shown on its own day and can be changed`() = runTest {
        food.addEntry(today, Meal.LUNCH, Food("Ayran", calories = 75), halfPortions = 3)
        food.addEntry(today.plusDays(1), Meal.SNACK, Food("Elma"), halfPortions = 2)
        val viewModel = FoodViewModel(food, water, suggestions, settings, profile, time)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }
        fun eaten() = viewModel.uiState.value!!.days[today]!!
        assertEquals(CalorieTotal(calories = 113, unknown = 0), eaten().calorieTotal())

        val id = eaten().single().id
        viewModel.update(id, calories = null, macros = null, halfPortions = 1)
        assertEquals(CalorieTotal(calories = 0, unknown = 1), eaten().calorieTotal())

        food.fails = true
        viewModel.remove(id)
        assertTrue(viewModel.uiState.value!!.hasFailed)
        assertEquals(1, eaten().size)
        viewModel.onFailureShown()
        food.fails = false
        viewModel.remove(id)
        assertFalse(viewModel.uiState.value!!.hasFailed)
        assertTrue(eaten().isEmpty())
    }

    @Test
    fun `another day can be picked`() = runTest {
        food.addEntry(today.minusDays(9), Meal.LUNCH, Food("Ayran"), halfPortions = 2)
        val viewModel = FoodViewModel(food, water, suggestions, settings, profile, time)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }

        viewModel.selectDate(today.minusDays(9))

        val state = viewModel.uiState.value!!
        assertEquals(1, state.days[state.selectedDate]!!.size)
        assertNull(state.days[today])
    }

    @Test
    fun `water is counted by day, with the goal that reminders use`() = runTest {
        water.addGlasses(today.minusDays(6), 4)
        val viewModel = FoodViewModel(food, water, suggestions, settings, profile, time)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }

        repeat(2) { viewModel.addWater(today, 1) }
        viewModel.addWater(today.minusDays(1), 1)
        viewModel.addWater(today.minusDays(1), -1)
        viewModel.setWaterGoal(10)

        val state = viewModel.uiState.value!!
        assertEquals(mapOf(today.minusDays(6) to 4, today to 2, today.minusDays(1) to 0), state.water)
        assertEquals(10, state.waterGoal)
        assertEquals(10, suggestions.rhythm.value.waterGlasses)
    }

    @Test
    fun `the last meal of the same kind can be eaten again`() = runTest {
        food.addEntry(today.minusDays(15), Meal.DINNER, Food("Pilav"), halfPortions = 2)
        food.addEntry(today.minusDays(4), Meal.BREAKFAST, Food("Menemen"), halfPortions = 2)
        food.addEntry(today.minusDays(2), Meal.BREAKFAST, Food("Simit", calories = 280), halfPortions = 3)
        food.addEntry(today.minusDays(2), Meal.BREAKFAST, Food("Çay"), halfPortions = 2)
        val viewModel = FoodViewModel(food, water, suggestions, settings, profile, time)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }

        val days = viewModel.uiState.value!!.days
        assertTrue(days.lastMeal(today, Meal.DINNER).isEmpty())
        viewModel.repeat(today, days.lastMeal(today, Meal.BREAKFAST))

        val eaten = viewModel.uiState.value!!.days[today]!!
        assertEquals(listOf("Simit" to 3, "Çay" to 2), eaten.map { it.food.name to it.halfPortions })
    }

    @Test
    fun `a goal is kept`() = runTest {
        val viewModel = FoodViewModel(food, water, suggestions, settings, profile, time)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }

        viewModel.setGoal(NutritionGoal(calories = 2_000))

        assertEquals(NutritionGoal(calories = 2_000), viewModel.uiState.value!!.goal)
    }
}
