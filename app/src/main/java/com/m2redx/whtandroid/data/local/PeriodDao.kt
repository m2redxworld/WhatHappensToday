package com.m2redx.whtandroid.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PeriodDao {

    @Query("SELECT * FROM periods ORDER BY startDay DESC")
    fun observePeriods(): Flow<List<PeriodEntity>>

    @Upsert
    suspend fun upsert(period: PeriodEntity)

    @Query("DELETE FROM periods WHERE startDay = :startDay")
    suspend fun delete(startDay: Long)

    @Query("DELETE FROM periods")
    suspend fun deleteAll()

    @Transaction
    suspend fun replace(replacedStartDay: Long, period: PeriodEntity) {
        delete(replacedStartDay)
        upsert(period)
    }
}
