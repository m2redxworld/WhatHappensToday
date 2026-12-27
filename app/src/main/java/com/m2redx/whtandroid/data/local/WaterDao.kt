package com.m2redx.whtandroid.data.local

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterDao {

    @Query("SELECT * FROM water_days WHERE epochDay BETWEEN :firstDay AND :lastDay")
    fun observe(firstDay: Long, lastDay: Long): Flow<List<WaterEntity>>

    /** In one statement, so that quick taps are all counted. */
    @Query(ADD_WATER)
    suspend fun add(epochDay: Long, glasses: Int)
}

/** Takes away when :glasses is negative, but never more than there is. */
internal const val ADD_WATER = """
    INSERT OR REPLACE INTO water_days (epochDay, glasses)
    VALUES (:epochDay, MAX(0, :glasses + COALESCE((SELECT glasses FROM water_days WHERE epochDay = :epochDay), 0)))
    """
