package com.m2redx.whtandroid.presentation.settings

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.domain.repository.BackupRepository
import com.m2redx.whtandroid.domain.repository.BackupSummary
import com.m2redx.whtandroid.domain.repository.NewerBackupException
import com.m2redx.whtandroid.domain.repository.NotABackupException
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BackupUiState(
    val isWorking: Boolean = false,
    /** How the last attempt went. */
    @param:StringRes val message: Int? = null,
    val hasFailed: Boolean = false,
    /** A backup that replaces everything once the user agrees. */
    val found: FoundBackup? = null,
)

data class FoundBackup(val uri: String, val summary: BackupSummary)

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val repository: BackupRepository,
    private val clock: Clock,
) : ViewModel() {

    private val state = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = state.asStateFlow()

    /** The day in the name tells backups apart. */
    fun fileName(): String = "WhatHappensToday-${LocalDate.now(clock.withZone(ZoneId.systemDefault()))}.whtbackup"

    fun save(uri: String) = work(R.string.backup_save_failed) {
        repository.save(uri)
        BackupUiState(message = R.string.backup_saved)
    }

    /** Only looks at the file; [restore] follows once the user agrees. */
    fun open(uri: String) = work(R.string.backup_open_failed) {
        BackupUiState(found = FoundBackup(uri, repository.inspect(uri)))
    }

    fun restore() {
        val uri = state.value.found?.uri ?: return
        work(R.string.backup_restore_failed) {
            repository.restore(uri)
            BackupUiState(message = R.string.backup_restored)
        }
    }

    fun dismiss() = state.update { it.copy(found = null) }

    private fun work(@StringRes failure: Int, action: suspend () -> BackupUiState) {
        if (state.value.isWorking) return
        state.value = BackupUiState(isWorking = true)
        viewModelScope.launch {
            state.value = try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: NotABackupException) {
                failed(R.string.backup_not_a_backup, e)
            } catch (e: NewerBackupException) {
                failed(R.string.backup_newer, e)
            } catch (e: Exception) {
                // Places for files and the database each have their own errors. None may close the app halfway.
                failed(failure, e)
            }
        }
    }

    private fun failed(@StringRes message: Int, error: Exception): BackupUiState {
        Log.e(TAG, "Backup or restore failed", error)
        return BackupUiState(message = message, hasFailed = true)
    }

    private companion object {
        const val TAG = "BackupViewModel"
    }
}
