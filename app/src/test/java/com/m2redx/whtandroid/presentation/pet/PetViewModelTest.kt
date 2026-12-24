package com.m2redx.whtandroid.presentation.pet

import com.m2redx.whtandroid.domain.model.Pet
import com.m2redx.whtandroid.domain.model.PetCare
import com.m2redx.whtandroid.domain.model.PetKind
import com.m2redx.whtandroid.presentation.eventform.EventForm
import com.m2redx.whtandroid.presentation.eventform.withScheduleFor
import com.m2redx.whtandroid.presentation.navigation.PetRoute
import com.m2redx.whtandroid.testing.FakeCurrentTime
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakePetRepository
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PetViewModelTest {

    private val zone = ZoneId.of("Europe/Istanbul")
    private val today = LocalDate.of(2026, 12, 24)
    private val now = today.atTime(12, 0).atZone(zone)
    private val events = FakeEventRepository()
    private val pets = FakePetRepository(events)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun care(id: String, care: PetCare, date: LocalDate = today, petId: String? = "p") =
        EventForm(title = id, date = date, petId = petId, zone = zone).withScheduleFor(care)
            .toEvent(existing = null, newId = id, now = now.toInstant())

    @Test
    fun `shows the care of this pet only`() = runTest {
        pets.savePet(Pet("p", "Pamuk", PetKind.CAT))
        listOf(
            care("feed", PetCare.FEED),
            care("vet", PetCare.VET),
            care("brush", PetCare.BRUSH, date = today.minusDays(1)),
            care("other", PetCare.FEED, petId = "q"),
        ).forEach { events.saveEvent(it) }
        val viewModel = PetViewModel(PetRoute("p"), pets, events, FakeCurrentTime(now))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }

        val cares = viewModel.uiState.value!!.cares
        assertEquals(listOf("feed", "vet", "brush"), cares.map { it.event.id })
        // A visit to the vet simply passes, and the weekly care is not due today.
        assertEquals(listOf("feed"), cares.filter { it.today != null }.map { it.event.id })

        viewModel.save("Boncuk", PetKind.DOG)
        assertEquals(Pet("p", "Boncuk", PetKind.DOG), viewModel.uiState.value!!.pet)

        viewModel.remove()
        assertNull(viewModel.uiState.value!!.pet)
        assertEquals(listOf("other"), events.events.value.map { it.id })
    }
}
