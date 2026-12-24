package com.m2redx.whtandroid.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface WeightDao {

    @Query("SELECT * FROM weights ORDER BY epochDay")
    fun observeWeights(): Flow<List<WeightEntity>>

    @Upsert
    suspend fun upsert(weight: WeightEntity)

    @Query("DELETE FROM weights WHERE epochDay = :epochDay")
    suspend fun delete(epochDay: Long)
}
