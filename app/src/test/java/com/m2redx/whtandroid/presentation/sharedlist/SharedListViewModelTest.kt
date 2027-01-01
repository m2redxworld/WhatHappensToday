package com.m2redx.whtandroid.presentation.sharedlist

import com.m2redx.whtandroid.domain.model.ListMember
import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.domain.model.SharedListState
import com.m2redx.whtandroid.domain.repository.NoConnectionException
import com.m2redx.whtandroid.testing.FakeProfileRepository
import com.m2redx.whtandroid.testing.FakeSharedListRepository
import com.m2redx.whtandroid.testing.FakeShoppingRepository
import java.io.IOException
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SharedListViewModelTest {

    private val lists = FakeSharedListRepository()
    private val shopping = FakeShoppingRepository()
    private val profiles = FakeProfileRepository()
    private val viewModel by lazy { SharedListViewModel(lists, shopping, profiles) }

    private val state get() = viewModel.uiState.value!!
    private val joined get() = state.list as SharedListState.Joined

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun test(block: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        block()
    }

    @Test
    fun `a list is started with a name`() = test {
        profiles.profile.value = Profile("Ayşe Yılmaz", "Ayşe", email = null, photoPath = null)
        assertEquals("Ayşe Yılmaz", state.name)

        viewModel.create("  ")
        assertEquals(SharedListState.None(), state.list)

        viewModel.create(" Ayşe ")
        assertEquals(listOf(ListMember("me", "Ayşe", isMe = true, isOwner = true)), joined.members)
        assertEquals(false, state.isWorking)
    }

    @Test
    fun `joining takes the right code`() = test {
        listOf("ABCD", "WRNG2345").forEach {
            viewModel.join(it, "Can")
            assertEquals(SharedListProblem.WRONG_CODE, state.problem)
            viewModel.onProblemShown()
            assertNull(state.problem)
        }
        viewModel.join("abcd-2345", "Can")
        assertEquals(listOf("Can"), joined.members.map { it.name })
    }

    @Test
    fun `problems are told apart and can be tried again`() = test {
        lists.error = NoConnectionException(null)
        viewModel.create("Ayşe")
        assertEquals(SharedListProblem.NO_CONNECTION to false, state.problem to state.isWorking)

        lists.error = IOException()
        viewModel.create("Ayşe")
        assertEquals(SharedListProblem.FAILED, state.problem)

        lists.error = null
        viewModel.create("Ayşe")
        assertNull(state.problem)
        assertTrue(state.list is SharedListState.Joined)
    }

    @Test
    fun `an invite stays until it is closed`() = test {
        viewModel.create("Ayşe")
        viewModel.invite()
        assertEquals("ABCD2345", state.invite?.code)
        viewModel.onInviteClosed()
        assertNull(state.invite)
    }

    @Test
    fun `what is typed becomes products`() = test {
        shopping.frequent.value = listOf("Peynir", "Süt")
        viewModel.create("Ayşe")
        viewModel.onInputChange("2 litre süt, ekmek, 3 pey")
        viewModel.addSuggestion("Peynir")

        assertEquals(listOf("Süt" to "2 litre", "Ekmek" to null, "Peynir" to "3"), joined.items.map { it.name to it.quantity })
        assertEquals("", viewModel.input)
        assertTrue("Süt" !in state.suggestions)
    }

    @Test
    fun `only what is checked is cleared`() = test {
        viewModel.create("Ayşe")
        viewModel.onInputChange("süt, ekmek")
        viewModel.addInput()
        viewModel.setChecked(joined.items.first(), true)
        viewModel.removeChecked()
        assertEquals(listOf("Ekmek"), joined.items.map { it.name })

        viewModel.edit(joined.items.single(), "tam buğday ekmeği", " ")
        assertEquals("Tam buğday ekmeği" to null, joined.items.single().let { it.name to it.quantity })
        viewModel.remove(joined.items.single())
        assertEquals(emptyList<Any>(), joined.items)
    }
}
