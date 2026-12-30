package com.m2redx.whtandroid.presentation.profile

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.Gender
import com.m2redx.whtandroid.domain.model.Medicine
import com.m2redx.whtandroid.domain.model.Pet
import com.m2redx.whtandroid.domain.model.PetKind
import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.domain.repository.CycleRepository
import com.m2redx.whtandroid.domain.repository.MedicineRepository
import com.m2redx.whtandroid.domain.repository.PetRepository
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    /** Null while nothing is known about the user. */
    val profile: Profile?,
    val body: BodyInfo = BodyInfo(),
    val pets: List<Pet> = emptyList(),
    val medicines: List<Medicine> = emptyList(),
    /** Whether to offer it: to women, and to anyone who already uses it. */
    val offersCycle: Boolean = false,
    val hasFailed: Boolean = false,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val petRepository: PetRepository,
    medicineRepository: MedicineRepository,
    cycleRepository: CycleRepository,
) : ViewModel() {

    private val hasFailed = MutableStateFlow(false)

    /** Null while loading. */
    val uiState: StateFlow<ProfileUiState?> =
        combine(
            profileRepository.profile,
            profileRepository.body,
            combine(petRepository.observePets(), medicineRepository.observeMedicines(), ::Pair),
            cycleRepository.settings,
            hasFailed,
        ) { profile, body, (pets, medicines), cycle, hasFailed ->
            ProfileUiState(profile, body, pets, medicines, body.gender == Gender.FEMALE || cycle.isOn, hasFailed)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setName(name: String) = launchReportingFailure { profileRepository.setOwnName(name.trim().ifEmpty { null }) }

    /** @param uri of the picture, or null to go back to the account's photo. */
    fun setPhoto(uri: String?) = launchReportingFailure { profileRepository.setOwnPhoto(uri) }

    fun setBody(body: BodyInfo) = launchReportingFailure { profileRepository.setBody(body) }

    fun addPet(name: String, kind: PetKind) =
        launchReportingFailure { petRepository.savePet(Pet(UUID.randomUUID().toString(), name, kind)) }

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
                Log.e(TAG, "Could not change the profile", e)
                hasFailed.value = true
            }
        }
    }

    private companion object {
        const val TAG = "ProfileViewModel"
    }
}
