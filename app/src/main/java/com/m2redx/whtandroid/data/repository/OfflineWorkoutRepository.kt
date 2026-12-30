package com.m2redx.whtandroid.data.repository

import com.m2redx.whtandroid.data.local.WorkoutDao
import com.m2redx.whtandroid.data.local.WorkoutExerciseEntity
import com.m2redx.whtandroid.data.local.WorkoutTemplateExerciseEntity
import com.m2redx.whtandroid.data.local.epochDayKey
import com.m2redx.whtandroid.data.local.eventDayOf
import com.m2redx.whtandroid.data.local.toEntity
import com.m2redx.whtandroid.data.local.toValues
import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.Exercise
import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.SetValues
import com.m2redx.whtandroid.domain.model.WorkoutSet
import com.m2redx.whtandroid.domain.model.WorkoutTemplate
import com.m2redx.whtandroid.domain.repository.WorkoutRepository
import com.m2redx.whtandroid.domain.workout.exerciseKey
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class OfflineWorkoutRepository @Inject constructor(private val dao: WorkoutDao) : WorkoutRepository {

    override fun observeExercises(day: EventDay): Flow<List<Exercise>> = combine(
        dao.observeExercises(day.eventId, day.epochDayKey),
        dao.observePreviousSets(day.eventId, day.epochDayKey),
    ) { exercises, previousRows ->
        val previous = previousRows.groupBy({ it.currentExerciseId }, { it.set.toValues(it.kind) })
        exercises.map { (exercise, sets) ->
            Exercise(
                id = exercise.id,
                name = exercise.name,
                kind = exercise.kind,
                sets = sets.sortedBy { it.id }.map { WorkoutSet(it.id, it.toValues(exercise.kind)) },
                previousSets = previous[exercise.id].orEmpty(),
            )
        }
    }

    override fun observeExerciseCounts(): Flow<Map<EventDay, Int>> =
        dao.observeCounts().map { rows -> rows.associate { eventDayOf(it.eventId, it.epochDay) to it.count } }

    override fun observeUsedExercises(kind: ExerciseKind): Flow<List<String>> = dao.observeNames(kind)

    override fun observeTemplates(): Flow<List<WorkoutTemplate>> = dao.observeTemplates().map { rows ->
        rows.map { (template, exercises) ->
            WorkoutTemplate(template.id, template.name, exercises.sortedBy { it.id }.map { it.name })
        }
    }

    override suspend fun saveTemplate(name: String, exercises: List<Exercise>) = dao.saveTemplate(
        name,
        exercises.map {
            WorkoutTemplateExerciseEntity(
                templateId = 0,
                name = it.name,
                kind = it.kind,
                setCount = if (it.kind == ExerciseKind.STRENGTH) it.sets.size else 0,
            )
        },
    )

    override suspend fun addFromTemplate(day: EventDay, templateId: Long) =
        dao.addFromTemplate(templateId) { newExercise(day, it.name, it.kind) }

    override suspend fun removeTemplate(id: Long) = dao.deleteTemplate(id)

    override suspend fun addExercise(day: EventDay, name: String, kind: ExerciseKind) =
        dao.addExerciseOnce(newExercise(day, name, kind))

    private fun newExercise(day: EventDay, name: String, kind: ExerciseKind) =
        WorkoutExerciseEntity(
            eventId = day.eventId,
            epochDay = day.epochDayKey,
            name = name,
            key = exerciseKey(name),
            kind = kind,
        )

    override suspend fun removeExercise(id: Long) = dao.deleteExercise(id)

    override suspend fun setSetCount(exerciseId: Long, count: Int) = dao.setSetCount(exerciseId, count)

    override suspend fun addSet(exerciseId: Long, values: SetValues) =
        dao.insertSet(values.toEntity(exerciseId = exerciseId))

    override suspend fun updateSet(id: Long, values: SetValues) = values.toEntity(id, exerciseId = 0).run {
        dao.updateSet(id, reps, weightGrams, seconds, meters)
    }

    override suspend fun removeSet(id: Long) = dao.deleteSet(id)
}
