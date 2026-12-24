package com.m2redx.whtandroid.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {

    @Query("SELECT * FROM food_entries WHERE epochDay BETWEEN :from AND :to ORDER BY id")
    fun observeEntries(from: Long, to: Long): Flow<List<FoodEntryEntity>>

    /** The latest entry of every food. */
    @Query("SELECT * FROM food_entries WHERE id IN (SELECT MAX(id) FROM food_entries GROUP BY `key`) ORDER BY id DESC")
    fun observeLatest(): Flow<List<FoodEntryEntity>>

    @Insert
    suspend fun insert(entry: FoodEntryEntity)

    @Query(
        """
        UPDATE food_entries SET calories = :calories, carbs = :carbs, protein = :protein, fat = :fat,
            halfPortions = :halfPortions
        WHERE id = :id
        """,
    )
    suspend fun update(id: Long, calories: Int?, carbs: Int?, protein: Int?, fat: Int?, halfPortions: Int)

    @Query("DELETE FROM food_entries WHERE id = :id")
    suspend fun delete(id: Long)
}
