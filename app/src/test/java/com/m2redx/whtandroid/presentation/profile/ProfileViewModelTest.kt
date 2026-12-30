package com.m2redx.whtandroid.presentation.profile

import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.PetKind
import com.m2redx.whtandroid.testing.FakeCycleRepository
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeMedicineRepository
import com.m2redx.whtandroid.testing.FakePetRepository
import com.m2redx.whtandroid.testing.FakeProfileRepository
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
        val viewModel = ProfileViewModel(
            FakeProfileRepository(), FakePetRepository(FakeEventRepository()), FakeMedicineRepository(), FakeCycleRepository(),
        )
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
}
