package com.m2redx.whtandroid.data.local

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Everything that can be searched. The comparing is not done here, because SQLite does not know Turkish letters. */
@Dao
interface SearchDao {

    @Query("SELECT * FROM events")
    fun observeEvents(): Flow<List<EventEntity>>

    /** Products on shopping lists and exercises of workouts. */
    @Query(
        """
        SELECT eventId, epochDay, name FROM shopping_items
        UNION ALL SELECT eventId, epochDay, name FROM workout_exercises
        """,
    )
    fun observeContents(): Flow<List<ContentNameRow>>
}

/** Result of a query, not a table. */
data class ContentNameRow(val eventId: String, val epochDay: Long, val name: String)
