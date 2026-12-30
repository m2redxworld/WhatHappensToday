package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.Exercise
import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.SetValues
import com.m2redx.whtandroid.domain.model.WorkoutTemplate
import kotlinx.coroutines.flow.Flow

interface WorkoutRepository {

    /** In the order they were added. */
    fun observeExercises(day: EventDay): Flow<List<Exercise>>

    /** Only has the days with at least one exercise. */
    fun observeExerciseCounts(): Flow<Map<EventDay, Int>>

    /** Names of the exercises the user has logged before, most recent first. */
    fun observeUsedExercises(kind: ExerciseKind): Flow<List<String>>

    /** Does nothing if the exercise is there already. */
    suspend fun addExercise(day: EventDay, name: String, kind: ExerciseKind)

    /** Removes the sets too. */
    suspend fun removeExercise(id: Long)

    /** Adds empty strength sets, or removes sets from the end. */
    suspend fun setSetCount(exerciseId: Long, count: Int)

    suspend fun addSet(exerciseId: Long, values: SetValues)

    suspend fun updateSet(id: Long, values: SetValues)

    suspend fun removeSet(id: Long)

    /** Newest first. */
    fun observeTemplates(): Flow<List<WorkoutTemplate>>

    /** Keeps the exercises and how many sets each has, but not what was lifted. Replaces one with the same name. */
    suspend fun saveTemplate(name: String, exercises: List<Exercise>)

    /** Adds the exercises that are not there yet, with empty sets. */
    suspend fun addFromTemplate(day: EventDay, templateId: Long)

    suspend fun removeTemplate(id: Long)
}
