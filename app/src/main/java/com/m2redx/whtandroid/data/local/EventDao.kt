package com.m2redx.whtandroid.data.local

import androidx.room.Dao
import androidx.room.Delete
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

    @Query("UPDATE events SET isCompleted = :isCompleted, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateCompleted(id: String, isCompleted: Boolean, updatedAt: Long)

    @Upsert
    suspend fun addCompletion(completion: EventCompletionEntity)

    @Delete
    suspend fun removeCompletion(completion: EventCompletionEntity)
}
