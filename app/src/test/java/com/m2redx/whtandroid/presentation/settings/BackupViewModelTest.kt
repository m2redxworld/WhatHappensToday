package com.m2redx.whtandroid.presentation.settings

import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.domain.repository.BackupRepository
import com.m2redx.whtandroid.domain.repository.BackupSummary
import com.m2redx.whtandroid.domain.repository.NewerBackupException
import com.m2redx.whtandroid.domain.repository.NotABackupException
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {

    private val summary = BackupSummary(Instant.EPOCH, 3, 2, 1, 0, 0, 0)
    private val calls = mutableListOf<String>()
    private var error: Exception? = null
    private var gate: CompletableDeferred<Unit>? = null
    private val repository = object : BackupRepository {
        override suspend fun save(uri: String) = call("save $uri")

        override suspend fun inspect(uri: String): BackupSummary {
            call("inspect $uri")
            return summary
        }

        override suspend fun restore(uri: String) = call("restore $uri")

        private suspend fun call(name: String) {
            calls += name
            gate?.await()
            error?.let { throw it }
        }
    }
    private lateinit var viewModel: BackupViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val clock = Clock.fixed(Instant.parse("2026-12-25T12:00:00Z"), ZoneOffset.UTC)
        viewModel = BackupViewModel(repository, clock)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the name of the file has the day in it`() {
        assertEquals("WhatHappensToday-2026-12-25.whtbackup", viewModel.fileName())
    }

    @Test
    fun `nothing is replaced until the user agrees`() {
        viewModel.open("a")
        assertEquals(FoundBackup("a", summary), viewModel.uiState.value.found)
        viewModel.dismiss()
        viewModel.restore()
        assertEquals(listOf("inspect a"), calls)

        viewModel.open("a")
        viewModel.restore()
        assertEquals("restore a", calls.last())
        assertEquals(BackupUiState(message = R.string.backup_restored), viewModel.uiState.value)
    }

    @Test
    fun `only one thing happens at a time`() {
        gate = CompletableDeferred()
        viewModel.save("a")
        assertTrue(viewModel.uiState.value.isWorking)
        viewModel.save("b")
        viewModel.open("c")
        gate?.complete(Unit)

        assertEquals(listOf("save a"), calls)
        assertEquals(BackupUiState(message = R.string.backup_saved), viewModel.uiState.value)
    }

    @Test
    fun `every failure says what went wrong`() {
        fun messageFor(problem: Exception): Int? {
            error = problem
            viewModel.open("a")
            assertNull(viewModel.uiState.value.found)
            assertTrue(viewModel.uiState.value.hasFailed)
            return viewModel.uiState.value.message
        }

        assertEquals(R.string.backup_not_a_backup, messageFor(NotABackupException()))
        assertEquals(R.string.backup_newer, messageFor(NewerBackupException()))
        assertEquals(R.string.backup_open_failed, messageFor(IOException()))
        assertEquals(R.string.backup_open_failed, messageFor(IllegalStateException()))
        viewModel.save("a")
        assertEquals(R.string.backup_save_failed, viewModel.uiState.value.message)
    }
}
