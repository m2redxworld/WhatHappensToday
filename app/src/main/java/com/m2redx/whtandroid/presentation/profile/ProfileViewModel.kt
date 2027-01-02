package com.m2redx.whtandroid.presentation.profile

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.DailyNeed
import com.m2redx.whtandroid.domain.model.DayRhythm
import com.m2redx.whtandroid.domain.model.Gender
import com.m2redx.whtandroid.domain.model.Medicine
import com.m2redx.whtandroid.domain.model.NutritionGoal
import com.m2redx.whtandroid.domain.model.PersonalDetails
import com.m2redx.whtandroid.domain.model.Pet
import com.m2redx.whtandroid.domain.model.PetKind
import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.domain.model.dailyNeed
import com.m2redx.whtandroid.domain.repository.CycleRepository
import com.m2redx.whtandroid.domain.repository.MedicineRepository
import com.m2redx.whtandroid.domain.repository.PetRepository
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import com.m2redx.whtandroid.domain.repository.SuggestionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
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
    val details: PersonalDetails = PersonalDetails(),
    /** What the body needs to come closer to the goal. */
    val need: DailyNeed = DailyNeed.MissingInfo,
    /** What the food screen counts towards. */
    val nutritionGoal: NutritionGoal = NutritionGoal(),
    val rhythm: DayRhythm = DayRhythm(),
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val petRepository: PetRepository,
    medicineRepository: MedicineRepository,
    cycleRepository: CycleRepository,
    private val suggestionRepository: SuggestionRepository,
    private val settingsRepository: SettingsRepository,
    currentTime: CurrentTime,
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
        }.combine(
            combine(
                profileRepository.details,
                suggestionRepository.rhythm,
                settingsRepository.nutritionGoal,
                currentTime.minutes.map { it.toLocalDate() }.distinctUntilChanged(),
                ::Answers,
            ),
        ) { state, (details, rhythm, goal, today) ->
            state.copy(
                details = details,
                need = state.body.dailyNeed(details.goal, today),
                nutritionGoal = goal,
                rhythm = rhythm,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setName(name: String) = launchReportingFailure { profileRepository.setOwnName(name.trim().ifEmpty { null }) }

    /** @param uri of the picture, or null to go back to the account's photo. */
    fun setPhoto(uri: String?) = launchReportingFailure { profileRepository.setOwnPhoto(uri) }

    fun setBody(body: BodyInfo) = launchReportingFailure { profileRepository.setBody(body) }

    fun setDetails(details: PersonalDetails) = launchReportingFailure { profileRepository.setDetails(details) }

    fun setRhythm(rhythm: DayRhythm) = launchReportingFailure { suggestionRepository.setRhythm(rhythm) }

    fun setNutritionGoal(goal: NutritionGoal) = launchReportingFailure { settingsRepository.setNutritionGoal(goal) }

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

    private data class Answers(
        val details: PersonalDetails,
        val rhythm: DayRhythm,
        val nutritionGoal: NutritionGoal,
        val today: LocalDate,
    )

    private companion object {
        const val TAG = "ProfileViewModel"
    }
}
