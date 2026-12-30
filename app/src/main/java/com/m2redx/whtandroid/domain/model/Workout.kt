package com.m2redx.whtandroid.domain.model

/** Decides what is written down for each set. */
enum class ExerciseKind {
    /** Repetitions and weight, as in the gym. */
    STRENGTH,

    /** Duration and distance, for running, swimming and other sports. */
    ENDURANCE,
}

/** @property previousSets what was done the last time this exercise was logged, in any event. */
data class Exercise(
    val id: Long,
    val name: String,
    val kind: ExerciseKind,
    val sets: List<WorkoutSet>,
    val previousSets: List<SetValues>,
) {
    /** What was really done: sets are chosen before they are filled in. */
    val doneSets: List<SetValues>
        get() = sets.map { it.values }.filter { it !is SetValues.Strength || it.reps != null }
}

data class WorkoutSet(val id: Long, val values: SetValues) {
    /** Chosen but not done yet. */
    val isEmpty: Boolean get() = (values as? SetValues.Strength)?.isEmpty == true
}

/** The exercises of a workout done before, to start another one from. */
data class WorkoutTemplate(val id: Long, val name: String, val exercises: List<String>)

/** Whole grams, metres and seconds, so that nothing is lost to rounding. */
sealed interface SetValues {

    /**
     * @property reps null until the set is done: the number of sets is chosen first.
     * @property weightGrams null when only the body is lifted.
     */
    data class Strength(val reps: Int?, val weightGrams: Int?) : SetValues {
        val isEmpty: Boolean get() = reps == null && weightGrams == null
    }

    /** At least one of the two is known. */
    data class Endurance(val seconds: Int?, val meters: Int?) : SetValues
}
