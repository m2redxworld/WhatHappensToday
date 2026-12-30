package com.m2redx.whtandroid.presentation.medicine

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.domain.model.Medicine
import com.m2redx.whtandroid.domain.repository.MedicineRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MedicineUiState(val medicines: List<Medicine>, val hasFailed: Boolean = false)

/** What the user fills in about a medicine. */
data class MedicineInput(
    val name: String,
    val halvesPerDose: Int,
    /** Null when it is not counted. */
    val remainingHalves: Int?,
    val times: Set<LocalTime>,
)

@HiltViewModel
class MedicineViewModel @Inject constructor(private val repository: MedicineRepository) : ViewModel() {

    private val hasFailed = MutableStateFlow(false)

    /** Null while loading. */
    val uiState: StateFlow<MedicineUiState?> = combine(repository.observeMedicines(), hasFailed, ::MedicineUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** @param id null for a new one. */
    fun save(id: String?, input: MedicineInput) = launchReportingFailure {
        with(input) {
            repository.saveMedicine(id ?: UUID.randomUUID().toString(), name.trim(), halvesPerDose, remainingHalves, times)
        }
    }

    fun addStock(id: String, halves: Int) = launchReportingFailure { repository.addStock(id, halves) }

    fun remove(id: String) = launchReportingFailure { repository.removeMedicine(id) }

    fun onFailureShown() {
        hasFailed.value = false
    }

    private fun launchReportingFailure(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not change the medicine", e)
                hasFailed.value = true
            }
        }
    }

    private companion object {
        const val TAG = "MedicineViewModel"
    }
}
