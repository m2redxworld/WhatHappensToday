package com.m2redx.whtandroid.presentation.workout

import android.util.Log
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.TurkishLocale
import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.Exercise
import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.SetValues
import com.m2redx.whtandroid.domain.model.WorkoutTemplate
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import com.m2redx.whtandroid.domain.repository.WorkoutRepository
import com.m2redx.whtandroid.domain.workout.RestTimer
import com.m2redx.whtandroid.presentation.navigation.WorkoutRoute
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class WorkoutUiState(
    val title: String,
    /** Null for a workout without a day of its own. */
    val date: LocalDate?,
    val exercises: List<Exercise>,
    /** Exercises logged before, most recent first. */
    val usedExercises: Map<ExerciseKind, List<String>> = emptyMap(),
    val templates: List<WorkoutTemplate> = emptyList(),
    val hasFailed: Boolean = false,
)

/** @property endsAt null while there is no rest. */
data class RestUiState(val seconds: Int, val endsAt: Instant? = null)

@HiltViewModel(assistedFactory = WorkoutViewModel.Factory::class)
class WorkoutViewModel @AssistedInject constructor(
    @Assisted route: WorkoutRoute,
    eventRepository: EventRepository,
    private val workoutRepository: WorkoutRepository,
    private val settingsRepository: SettingsRepository,
    private val restTimer: RestTimer,
) : ViewModel() {

    private val day = EventDay(route.eventId, route.epochDay?.let(LocalDate::ofEpochDay))
    private val hasFailed = MutableStateFlow(false)

    /** Keeps quick changes in order, so that the last thing typed is what stays. */
    private val writes = Mutex()

    /**
     * What is typed into strength sets, by set id. Compose state, because a text field must see its own changes at
     * once. Sets that were not touched are missing.
     */
    private val _inputs = mutableStateMapOf<Long, SetInput>()
    val inputs: Map<Long, SetInput> get() = _inputs

    /** Null while loading. */
    val uiState: StateFlow<WorkoutUiState?> = combine(
        flow { emit(eventRepository.getEvent(route.eventId)) },
        workoutRepository.observeExercises(day),
        combine(
            workoutRepository.observeUsedExercises(ExerciseKind.STRENGTH),
            workoutRepository.observeUsedExercises(ExerciseKind.ENDURANCE),
        ) { strength, endurance -> mapOf(ExerciseKind.STRENGTH to strength, ExerciseKind.ENDURANCE to endurance) },
        workoutRepository.observeTemplates(),
        hasFailed,
    ) { event, exercises, used, templates, hasFailed ->
        WorkoutUiState(
            title = event?.title.orEmpty(),
            date = day.date ?: event?.firstDate,
            exercises = exercises,
            usedExercises = used,
            templates = templates,
            hasFailed = hasFailed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Null while loading. */
    val rest: StateFlow<RestUiState?> = combine(settingsRepository.restSeconds, restTimer.endsAt, ::RestUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun startRest() {
        rest.value?.let { restTimer.start(it.seconds) }
    }

    fun extendRest() = restTimer.extend(EXTRA_REST_SECONDS)

    fun stopRest() = restTimer.stop()

    fun setRestSeconds(seconds: Int) = launchReportingFailure { settingsRepository.setRestSeconds(seconds) }

    fun saveTemplate(name: String) {
        val exercises = uiState.value?.exercises.orEmpty()
        if (name.isBlank() || exercises.isEmpty()) return
        launchReportingFailure { workoutRepository.saveTemplate(name.trim(), exercises) }
    }

    fun addFromTemplate(template: WorkoutTemplate) =
        launchReportingFailure { workoutRepository.addFromTemplate(day, template.id) }

    fun removeTemplate(template: WorkoutTemplate) =
        launchReportingFailure { workoutRepository.removeTemplate(template.id) }

    /** Fills in what was done the last time, to change where needed. Leaves sets beyond those empty. */
    fun fillLikeLastTime(exercise: Exercise) = launchReportingFailure {
        val previous = exercise.previousSets
        if (exercise.sets.size < previous.size) workoutRepository.setSetCount(exercise.id, previous.size)
        val sets = workoutRepository.observeExercises(day).first().find { it.id == exercise.id }?.sets.orEmpty()
        sets.zip(previous).forEach { (set, values) ->
            _inputs.remove(set.id)
            workoutRepository.updateSet(set.id, values)
        }
    }

    fun addExercise(name: String, kind: ExerciseKind) {
        if (name.isBlank()) return
        val capitalised = name.trim().replaceFirstChar { it.titlecase(TurkishLocale) }
        launchReportingFailure { workoutRepository.addExercise(day, capitalised, kind) }
    }

    fun removeExercise(exercise: Exercise) =
        launchReportingFailure { workoutRepository.removeExercise(exercise.id) }

    fun setSetCount(exercise: Exercise, count: Int) =
        launchReportingFailure { workoutRepository.setSetCount(exercise.id, count) }

    /** Saves right away, unless something typed is not a number. */
    fun onInputChange(setId: Long, input: SetInput) {
        _inputs[setId] = input
        val values = input.toValues(ExerciseKind.STRENGTH) ?: return
        launchReportingFailure { workoutRepository.updateSet(setId, values) }
    }

    /** For doing the same set several times, such as 3 × 10. */
    fun copyFirstSetToEmptyOnes(exercise: Exercise) {
        val first = exercise.sets.firstOrNull()?.values ?: return
        exercise.sets.filter { it.isEmpty }.forEach { onInputChange(it.id, first.toInput()) }
    }

    fun addSet(exercise: Exercise, values: SetValues) =
        launchReportingFailure { workoutRepository.addSet(exercise.id, values) }

    fun updateSet(id: Long, values: SetValues) = launchReportingFailure { workoutRepository.updateSet(id, values) }

    fun removeSet(id: Long) = launchReportingFailure { workoutRepository.removeSet(id) }

    /** Calls [onSaved] once everything entered so far is stored, and not at all if something could not be. */
    fun finish(onSaved: () -> Unit) {
        viewModelScope.launch {
            writes.withLock {}
            if (!hasFailed.value) onSaved()
        }
    }

    fun onFailureShown() {
        hasFailed.value = false
    }

    private fun launchReportingFailure(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                writes.withLock { block() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not change the workout", e)
                hasFailed.value = true
            }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(route: WorkoutRoute): WorkoutViewModel
    }

    private companion object {
        const val TAG = "WorkoutViewModel"
        const val EXTRA_REST_SECONDS = 15
    }
}
