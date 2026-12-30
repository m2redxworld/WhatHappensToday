package com.m2redx.whtandroid.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.SetValues
import kotlinx.serialization.Serializable

/**
 * @property id grows with every exercise, so it also tells which one was logged later.
 * @property epochDay day of a recurring event, or [ONE_OFF_DAY].
 * @property key the same for all spellings of the name.
 */
@Serializable
@Entity(
    tableName = "workout_exercises",
    indices = [Index("eventId", "epochDay"), Index("key")],
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class WorkoutExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventId: String,
    val epochDay: Long,
    val name: String,
    val key: String,
    val kind: ExerciseKind,
)

/** Uses [reps] and [weightGrams], or [seconds] and [meters]. All are null until the set is done. */
@Serializable
@Entity(
    tableName = "workout_sets",
    indices = [Index("exerciseId")],
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: Long,
    val reps: Int?,
    val weightGrams: Int?,
    val seconds: Int?,
    val meters: Int?,
)

/** A workout to start from, such as a leg day. */
@Serializable
@Entity(tableName = "workout_templates")
data class WorkoutTemplateEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

/** @property setCount only for strength. */
@Serializable
@Entity(
    tableName = "workout_template_exercises",
    indices = [Index("templateId")],
    foreignKeys = [
        ForeignKey(
            entity = WorkoutTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class WorkoutTemplateExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: Long,
    val name: String,
    val kind: ExerciseKind,
    val setCount: Int,
)

/** Results of queries, not tables. */
data class TemplateWithExercises(
    @Embedded val template: WorkoutTemplateEntity,
    @Relation(parentColumn = "id", entityColumn = "templateId") val exercises: List<WorkoutTemplateExerciseEntity>,
)

data class ExerciseWithSets(
    @Embedded val exercise: WorkoutExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "exerciseId") val sets: List<WorkoutSetEntity>,
)

data class PreviousSetRow(val currentExerciseId: Long, val kind: ExerciseKind, @Embedded val set: WorkoutSetEntity)

data class ExerciseCountRow(val eventId: String, val epochDay: Long, val count: Int)

fun WorkoutSetEntity.toValues(kind: ExerciseKind): SetValues = when (kind) {
    ExerciseKind.STRENGTH -> SetValues.Strength(reps, weightGrams)
    ExerciseKind.ENDURANCE -> SetValues.Endurance(seconds, meters)
}

fun SetValues.toEntity(id: Long = 0, exerciseId: Long): WorkoutSetEntity {
    val strength = this as? SetValues.Strength
    val endurance = this as? SetValues.Endurance
    return WorkoutSetEntity(
        id = id,
        exerciseId = exerciseId,
        reps = strength?.reps,
        weightGrams = strength?.weightGrams,
        seconds = endurance?.seconds,
        meters = endurance?.meters,
    )
}
