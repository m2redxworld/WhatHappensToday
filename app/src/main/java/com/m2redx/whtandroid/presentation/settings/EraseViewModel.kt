package com.m2redx.whtandroid.presentation.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.domain.repository.DataEraser
import com.m2redx.whtandroid.domain.repository.NoConnectionException
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** @property needsConnection nothing was deleted, because the shared list can only be left online. */
data class EraseUiState(val isWorking: Boolean = false, val hasFailed: Boolean = false, val needsConnection: Boolean = false)

@HiltViewModel
class EraseViewModel @Inject constructor(private val eraser: DataEraser) : ViewModel() {

    private val state = MutableStateFlow(EraseUiState())
    val uiState: StateFlow<EraseUiState> = state.asStateFlow()

    /** There is nothing to say when it works: the welcome takes the place of every other screen. */
    fun erase() {
        if (state.value.isWorking) return
        state.value = EraseUiState(isWorking = true)
        viewModelScope.launch {
            state.value = try {
                eraser.eraseEverything()
                EraseUiState()
            } catch (e: CancellationException) {
                throw e
            } catch (e: NoConnectionException) {
                Log.w(TAG, "Could not leave the shared list", e)
                EraseUiState(hasFailed = true, needsConnection = true)
            } catch (e: Exception) {
                // The database, the settings and the files each have their own errors.
                Log.e(TAG, "Could not erase everything", e)
                EraseUiState(hasFailed = true)
            }
        }
    }

    private companion object {
        const val TAG = "EraseViewModel"
    }
}
