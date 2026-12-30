package com.m2redx.whtandroid.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    /** One-off events starting in the range, plus every recurring event that has started before its end. */
    @Query(
        """
        SELECT * FROM events
        WHERE startAt < :endExclusive AND (startAt >= :startInclusive OR recurrenceRule IS NOT NULL)
        """,
    )
    fun observeCandidates(startInclusive: Long, endExclusive: Long): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE startAt IS NULL ORDER BY isCompleted, createdAt DESC")
    fun observeUndated(): Flow<List<EventEntity>>

    @Query("SELECT * FROM event_completions WHERE scheduledEpochDay BETWEEN :firstDay AND :lastDay")
    fun observeCompletions(firstDay: Long, lastDay: Long): Flow<List<EventCompletionEntity>>

    @Query("SELECT * FROM event_completions")
    fun observeAllCompletions(): Flow<List<EventCompletionEntity>>

    /** Emits after every change to the table, even when the number stays the same. */
    @Query("SELECT COUNT(*) FROM events")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun findById(id: String): EventEntity?

    @Upsert
    suspend fun upsert(event: EventEntity)

    @Query("UPDATE shopping_items SET epochDay = :to WHERE eventId = :eventId AND epochDay = :from")
    suspend fun moveShoppingList(eventId: String, from: Long, to: Long)

    @Query("UPDATE workout_exercises SET epochDay = :to WHERE eventId = :eventId AND epochDay = :from")
    suspend fun moveWorkout(eventId: String, from: Long, to: Long)

    /** Lists and workouts are kept per day once an event repeats, so they have to follow when that changes. */
    @Transaction
    suspend fun upsertMovingContent(event: EventEntity, from: Long, to: Long) {
        upsert(event)
        moveShoppingList(event.id, from, to)
        moveWorkout(event.id, from, to)
    }

    @Upsert
    suspend fun upsertAll(events: List<EventEntity>)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM event_completions WHERE eventId = :id")
    suspend fun findCompletions(id: String): List<EventCompletionEntity>

    @Query("SELECT * FROM shopping_items WHERE eventId = :id")
    suspend fun findShoppingItems(id: String): List<ShoppingItemEntity>

    @Transaction
    @Query("SELECT * FROM workout_exercises WHERE eventId = :id")
    suspend fun findExercises(id: String): List<ExerciseWithSets>

    /** Everything that belongs to the event goes with it. Null when there is no such event. */
    @Transaction
    suspend fun deleteWithContent(id: String): DeletedEvent? {
        val event = findById(id) ?: return null
        val deleted = DeletedEvent(event, findCompletions(id), findShoppingItems(id), findExercises(id))
        deleteById(id)
        return deleted
    }

    @Insert
    suspend fun insertContent(
        completions: List<EventCompletionEntity>,
        items: List<ShoppingItemEntity>,
        exercises: List<WorkoutExerciseEntity>,
        sets: List<WorkoutSetEntity>,
    )

    @Transaction
    suspend fun restore(deleted: DeletedEvent) {
        // Already restored.
        if (findById(deleted.event.id) != null) return
        upsert(deleted.event)
        insertContent(
            completions = deleted.completions,
            items = deleted.items,
            exercises = deleted.exercises.map { it.exercise },
            sets = deleted.exercises.flatMap { it.sets },
        )
    }

    /** @return how many rows changed, so 0 if it was that way already. */
    @Query("UPDATE events SET isCompleted = :isCompleted, updatedAt = :updatedAt WHERE id = :id AND isCompleted != :isCompleted")
    suspend fun updateCompleted(id: String, isCompleted: Boolean, updatedAt: Long): Int

    /** @return -1 if it was there already. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addCompletion(completion: EventCompletionEntity): Long

    @Delete
    suspend fun removeCompletion(completion: EventCompletionEntity): Int

    @Query(ADD_WATER)
    suspend fun addWater(epochDay: Long, glasses: Int)

    /** Does nothing for other events, or when what is left is not counted. */
    @Query(
        """
        UPDATE medicines SET remainingHalves = MAX(0, remainingHalves + :doses * halvesPerDose)
        WHERE id = (SELECT medicineId FROM events WHERE id = :eventId)
        """,
    )
    suspend fun addDoses(eventId: String, doses: Int)

    /** @param water what is drunk by completing it, and taken away again when that is undone. */
    @Transaction
    suspend fun setCompleted(id: String, isCompleted: Boolean, updatedAt: Long, water: WaterEntity?) {
        val hasChanged = updateCompleted(id, isCompleted, updatedAt) > 0
        if (hasChanged) addDoses(id, if (isCompleted) -1 else 1)
        if (hasChanged && water != null) addWater(water.epochDay, if (isCompleted) water.glasses else -water.glasses)
    }

    /** The same for one day of a recurring event. */
    @Transaction
    suspend fun setCompleted(completion: EventCompletionEntity, isCompleted: Boolean, glasses: Int?) {
        val hasChanged = if (isCompleted) addCompletion(completion) != -1L else removeCompletion(completion) > 0
        if (hasChanged) addDoses(completion.eventId, if (isCompleted) -1 else 1)
        if (hasChanged && glasses != null) addWater(completion.scheduledEpochDay, if (isCompleted) glasses else -glasses)
    }
}

/** An event with all that was deleted along with it, to be able to put it back. */
data class DeletedEvent(
    val event: EventEntity,
    val completions: List<EventCompletionEntity>,
    val items: List<ShoppingItemEntity>,
    val exercises: List<ExerciseWithSets>,
)
