package com.m2redx.whtandroid.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.m2redx.whtandroid.domain.model.ExerciseKind
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Transaction
    @Query("SELECT * FROM workout_exercises WHERE eventId = :eventId AND epochDay = :epochDay ORDER BY id")
    fun observeExercises(eventId: String, epochDay: Long): Flow<List<ExerciseWithSets>>

    /** For every exercise of the day, the sets of the last earlier time it was done. */
    @Query(
        """
        SELECT shown.id AS currentExerciseId, shown.kind AS kind, workout_sets.*
        FROM workout_exercises AS shown
        JOIN workout_sets ON workout_sets.exerciseId = (
            SELECT earlier.id FROM workout_exercises AS earlier
            WHERE earlier.`key` = shown.`key` AND earlier.kind = shown.kind AND earlier.id < shown.id
                AND EXISTS (
                    SELECT 1 FROM workout_sets AS s
                    WHERE s.exerciseId = earlier.id AND COALESCE(s.reps, s.seconds, s.meters) IS NOT NULL
                )
            ORDER BY earlier.id DESC LIMIT 1
        )
        WHERE shown.eventId = :eventId AND shown.epochDay = :epochDay
            AND COALESCE(workout_sets.reps, workout_sets.seconds, workout_sets.meters) IS NOT NULL
        ORDER BY workout_sets.id
        """,
    )
    fun observePreviousSets(eventId: String, epochDay: Long): Flow<List<PreviousSetRow>>

    @Query("SELECT eventId, epochDay, COUNT(*) AS count FROM workout_exercises GROUP BY eventId, epochDay")
    fun observeCounts(): Flow<List<ExerciseCountRow>>

    @Query("SELECT name FROM workout_exercises WHERE kind = :kind GROUP BY `key` ORDER BY MAX(id) DESC")
    fun observeNames(kind: ExerciseKind): Flow<List<String>>

    @Query(
        """
        SELECT EXISTS (
            SELECT 1 FROM workout_exercises
            WHERE eventId = :eventId AND epochDay = :epochDay AND `key` = :key AND kind = :kind
        )
        """,
    )
    suspend fun hasExercise(eventId: String, epochDay: Long, key: String, kind: ExerciseKind): Boolean

    @Insert
    suspend fun insertExercise(exercise: WorkoutExerciseEntity)

    @Transaction
    suspend fun addExerciseOnce(exercise: WorkoutExerciseEntity) {
        if (!hasExercise(exercise.eventId, exercise.epochDay, exercise.key, exercise.kind)) insertExercise(exercise)
    }

    @Query("DELETE FROM workout_exercises WHERE id = :id")
    suspend fun deleteExercise(id: Long)

    @Query("SELECT id FROM workout_sets WHERE exerciseId = :exerciseId ORDER BY id")
    suspend fun findSetIds(exerciseId: Long): List<Long>

    @Transaction
    suspend fun setSetCount(exerciseId: Long, count: Int) {
        val ids = findSetIds(exerciseId)
        ids.drop(count).forEach { deleteSet(it) }
        repeat(count - ids.size) {
            insertSet(
                WorkoutSetEntity(exerciseId = exerciseId, reps = null, weightGrams = null, seconds = null, meters = null),
            )
        }
    }

    @Insert
    suspend fun insertSet(set: WorkoutSetEntity)

    @Query(
        "UPDATE workout_sets SET reps = :reps, weightGrams = :weightGrams, seconds = :seconds, meters = :meters " +
            "WHERE id = :id",
    )
    suspend fun updateSet(id: Long, reps: Int?, weightGrams: Int?, seconds: Int?, meters: Int?)

    @Query("DELETE FROM workout_sets WHERE id = :id")
    suspend fun deleteSet(id: Long)

    @Transaction
    @Query("SELECT * FROM workout_templates ORDER BY id DESC")
    fun observeTemplates(): Flow<List<TemplateWithExercises>>

    @Transaction
    @Query("SELECT * FROM workout_templates WHERE id = :id")
    suspend fun findTemplate(id: Long): TemplateWithExercises?

    @Query("DELETE FROM workout_templates WHERE name = :name")
    suspend fun deleteTemplatesNamed(name: String)

    @Query("DELETE FROM workout_templates WHERE id = :id")
    suspend fun deleteTemplate(id: Long)

    @Insert
    suspend fun insertTemplate(template: WorkoutTemplateEntity): Long

    @Insert
    suspend fun insertTemplateExercises(exercises: List<WorkoutTemplateExerciseEntity>)

    /** Takes the place of one with the same name. */
    @Transaction
    suspend fun saveTemplate(name: String, exercises: List<WorkoutTemplateExerciseEntity>) {
        deleteTemplatesNamed(name)
        val id = insertTemplate(WorkoutTemplateEntity(name = name))
        insertTemplateExercises(exercises.map { it.copy(templateId = id) })
    }

    @Query("SELECT id FROM workout_exercises WHERE eventId = :eventId AND epochDay = :epochDay AND `key` = :key AND kind = :kind")
    suspend fun findExerciseId(eventId: String, epochDay: Long, key: String, kind: ExerciseKind): Long?

    /** All or nothing. Exercises that are there already stay as they are. */
    @Transaction
    suspend fun addFromTemplate(templateId: Long, toExercise: (WorkoutTemplateExerciseEntity) -> WorkoutExerciseEntity) {
        findTemplate(templateId)?.exercises.orEmpty().sortedBy { it.id }.forEach {
            val exercise = toExercise(it)
            with(exercise) {
                if (!hasExercise(eventId, epochDay, key, kind)) {
                    insertExercise(exercise)
                    setSetCount(findExerciseId(eventId, epochDay, key, kind)!!, it.setCount)
                }
            }
        }
    }
}
