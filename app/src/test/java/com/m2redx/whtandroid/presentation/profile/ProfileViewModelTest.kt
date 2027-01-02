package com.m2redx.whtandroid.presentation.profile

import com.m2redx.whtandroid.domain.model.Activity
import com.m2redx.whtandroid.domain.model.BodyGoal
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.DailyNeed
import com.m2redx.whtandroid.domain.model.DayRhythm
import com.m2redx.whtandroid.domain.model.Gender
import com.m2redx.whtandroid.domain.model.NutritionGoal
import com.m2redx.whtandroid.domain.model.PersonalDetails
import com.m2redx.whtandroid.domain.model.PetKind
import com.m2redx.whtandroid.domain.model.WeightAim
import com.m2redx.whtandroid.testing.FakeCurrentTime
import com.m2redx.whtandroid.testing.FakeCycleRepository
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeMedicineRepository
import com.m2redx.whtandroid.testing.FakePetRepository
import com.m2redx.whtandroid.testing.FakeProfileRepository
import com.m2redx.whtandroid.testing.FakeSettingsRepository
import com.m2redx.whtandroid.testing.FakeSuggestionRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `name, photo and pets can be entered`() = runTest {
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }
        fun state() = viewModel.uiState.value!!
        assertEquals(ProfileUiState(profile = null), state())

        viewModel.setName("  Ada Yılmaz ")
        viewModel.addPet("Pamuk", PetKind.CAT)
        assertEquals("Ada Yılmaz", state().profile?.name)
        assertEquals(listOf("Pamuk" to PetKind.CAT), state().pets.map { it.name to it.kind })

        viewModel.setBody(BodyInfo(heightCm = 170))
        assertEquals(170, state().body.heightCm)

        viewModel.setPhoto("broken")
        assertTrue(state().hasFailed)
        viewModel.onFailureShown()

        viewModel.setName(" ")
        assertNull(state().profile)
    }

    @Test
    fun `the need follows the answers, the goal for food only when asked`() = runTest {
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }
        fun state() = viewModel.uiState.value!!
        assertEquals(DailyNeed.MissingInfo, state().need)

        viewModel.setBody(BodyInfo(Gender.MALE, LocalDate.of(1990, 1, 1), 180, 90.0))
        val details = PersonalDetails(goal = BodyGoal(Activity.MEDIUM, WeightAim.LOSE, 80.0))
        viewModel.setDetails(details)
        val need = state().need as DailyNeed.Known
        assertEquals(details, state().details)
        assertEquals(WeightAim.LOSE, need.aim)
        assertEquals(NutritionGoal(), state().nutritionGoal)

        viewModel.setNutritionGoal(need.goal)
        assertEquals(need.goal, state().nutritionGoal)

        viewModel.setRhythm(DayRhythm(workDays = setOf(DayOfWeek.MONDAY)))
        assertEquals(setOf(DayOfWeek.MONDAY), state().rhythm.workDays)
    }

    private fun viewModel() = ProfileViewModel(
        FakeProfileRepository(), FakePetRepository(FakeEventRepository()), FakeMedicineRepository(), FakeCycleRepository(),
        FakeSuggestionRepository(), FakeSettingsRepository(),
        FakeCurrentTime(LocalDate.of(2026, 12, 24).atTime(12, 0).atZone(ZoneOffset.UTC)),
    )
}
