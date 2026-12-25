package com.m2redx.whtandroid.presentation.shopping

import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.ShoppingItem
import com.m2redx.whtandroid.presentation.navigation.ShoppingListRoute
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeShoppingRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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
class ShoppingListViewModelTest {

    private val repository = FakeShoppingRepository()
    private val day = EventDay("a", LocalDate.of(2026, 12, 26))
    private val route = ShoppingListRoute(day.eventId, day.date?.toEpochDay())
    private val viewModel by lazy { ShoppingListViewModel(route, FakeEventRepository(), repository) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `typed products are added to the list of the day and the field is cleared`() = runTest {
        viewModel.onInputChange("2 litre süt, ıspanak")
        viewModel.addInput()

        assertEquals(listOf("Süt" to "2 litre", "Ispanak" to null), added())
        assertEquals("", viewModel.input)
    }

    @Test
    fun `finishing also adds what is still being typed`() = runTest {
        var isSaved = false
        viewModel.onInputChange("süt")
        viewModel.finish { isSaved = true }

        assertEquals(listOf("Süt" to null), added())
        assertTrue(isSaved)
    }

    @Test
    fun `suggestion completes the last product and keeps the ones before it`() = runTest {
        viewModel.onInputChange("süt, 2 kilo dom")
        viewModel.addSuggestion("Domates")

        assertEquals(listOf("Süt" to null, "Domates" to "2 kilo"), added())
    }

    @Test
    fun `items are checked, edited and removed`() = runTest {
        collectState()
        viewModel.onInputChange("süt")
        viewModel.addInput()
        fun item() = viewModel.uiState.value!!.items.single()

        viewModel.setChecked(item(), isChecked = true)
        viewModel.edit(item(), " ", "1")
        assertEquals("Süt", item().name)
        viewModel.edit(item(), "ayran", " 3 ")
        assertEquals(listOf("Ayran", "3", true), item().run { listOf(name, quantity, isChecked) })

        viewModel.remove(item())
        assertTrue(viewModel.uiState.value!!.items.isEmpty())
    }

    @Test
    fun `only leftovers missing from the list are offered and moved`() = runTest {
        repository.leftovers.value = listOf(item("1", "süt"), item("2", "Çay"))
        repository.lists.value = mapOf(day to listOf(item("3", "Süt")))
        collectState()
        assertEquals(listOf("Çay"), viewModel.uiState.value!!.leftovers.map { it.name })

        viewModel.takeLeftovers()

        assertEquals(listOf("Süt", "Çay"), viewModel.uiState.value!!.items.map { it.name })
    }

    private fun added() = repository.lists.value[day].orEmpty().map { it.name to it.quantity }

    private fun item(id: String, name: String) = ShoppingItem(id, name, quantity = null, isChecked = false)

    private fun TestScope.collectState() =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect { } }
}
