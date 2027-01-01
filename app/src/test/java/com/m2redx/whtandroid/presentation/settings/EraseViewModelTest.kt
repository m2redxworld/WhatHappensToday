package com.m2redx.whtandroid.presentation.settings

import com.m2redx.whtandroid.domain.repository.DataEraser
import com.m2redx.whtandroid.domain.repository.NoConnectionException
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EraseViewModelTest {

    private var calls = 0
    private var error: Exception? = null
    private val gate = CompletableDeferred<Unit>()
    private val viewModel = EraseViewModel(
        object : DataEraser {
            override suspend fun eraseEverything() {
                calls++
                gate.await()
                error?.let { throw it }
            }
        },
    )

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `erases once at a time`() {
        viewModel.erase()
        viewModel.erase()
        assertEquals(EraseUiState(isWorking = true), viewModel.uiState.value)
        gate.complete(Unit)

        assertEquals(1, calls)
        assertEquals(EraseUiState(), viewModel.uiState.value)
    }

    @Test
    fun `without a connection the shared list cannot be left`() {
        gate.complete(Unit)
        error = NoConnectionException(null)
        viewModel.erase()
        assertEquals(EraseUiState(hasFailed = true, needsConnection = true), viewModel.uiState.value)
    }

    @Test
    fun `a failure is shown and can be tried again`() {
        gate.complete(Unit)
        error = IOException()
        viewModel.erase()
        assertEquals(EraseUiState(hasFailed = true), viewModel.uiState.value)

        error = null
        viewModel.erase()
        assertEquals(EraseUiState(), viewModel.uiState.value)
    }
}
