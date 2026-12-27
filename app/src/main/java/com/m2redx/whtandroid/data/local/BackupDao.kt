package com.m2redx.whtandroid.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

/** Whole tables, for backups. Call within a transaction. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM events")
    suspend fun events(): List<EventEntity>

    @Query("SELECT * FROM event_completions")
    suspend fun completions(): List<EventCompletionEntity>

    @Query("SELECT * FROM shopping_items")
    suspend fun shoppingItems(): List<ShoppingItemEntity>

    @Query("SELECT * FROM shopping_products")
    suspend fun shoppingProducts(): List<ShoppingProductEntity>

    @Query("SELECT * FROM workout_exercises")
    suspend fun exercises(): List<WorkoutExerciseEntity>

    @Query("SELECT * FROM workout_sets")
    suspend fun sets(): List<WorkoutSetEntity>

    @Query("SELECT * FROM food_entries")
    suspend fun foods(): List<FoodEntryEntity>

    @Query("SELECT * FROM pets")
    suspend fun pets(): List<PetEntity>

    @Query("SELECT * FROM weights")
    suspend fun weights(): List<WeightEntity>

    @Query("SELECT * FROM periods")
    suspend fun periods(): List<PeriodEntity>

    @Query("SELECT * FROM water_days")
    suspend fun water(): List<WaterEntity>

    @Query("DELETE FROM events")
    suspend fun deleteEvents()

    @Query("DELETE FROM event_completions")
    suspend fun deleteCompletions()

    @Query("DELETE FROM shopping_items")
    suspend fun deleteShoppingItems()

    @Query("DELETE FROM shopping_products")
    suspend fun deleteShoppingProducts()

    @Query("DELETE FROM workout_exercises")
    suspend fun deleteExercises()

    @Query("DELETE FROM workout_sets")
    suspend fun deleteSets()

    @Query("DELETE FROM food_entries")
    suspend fun deleteFoods()

    @Query("DELETE FROM pets")
    suspend fun deletePets()

    @Query("DELETE FROM weights")
    suspend fun deleteWeights()

    @Query("DELETE FROM periods")
    suspend fun deletePeriods()

    @Query("DELETE FROM water_days")
    suspend fun deleteWater()

    @Insert
    suspend fun insertEvents(rows: List<EventEntity>)

    @Insert
    suspend fun insertCompletions(rows: List<EventCompletionEntity>)

    @Insert
    suspend fun insertShoppingItems(rows: List<ShoppingItemEntity>)

    @Insert
    suspend fun insertShoppingProducts(rows: List<ShoppingProductEntity>)

    @Insert
    suspend fun insertExercises(rows: List<WorkoutExerciseEntity>)

    @Insert
    suspend fun insertSets(rows: List<WorkoutSetEntity>)

    @Insert
    suspend fun insertFoods(rows: List<FoodEntryEntity>)

    @Insert
    suspend fun insertPets(rows: List<PetEntity>)

    @Insert
    suspend fun insertWeights(rows: List<WeightEntity>)

    @Insert
    suspend fun insertPeriods(rows: List<PeriodEntity>)

    @Insert
    suspend fun insertWater(rows: List<WaterEntity>)
}
