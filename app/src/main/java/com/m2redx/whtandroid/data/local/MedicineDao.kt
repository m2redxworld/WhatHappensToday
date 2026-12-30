package com.m2redx.whtandroid.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicineDao {

    @Query("SELECT * FROM medicines ORDER BY createdAt")
    fun observeMedicines(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM events WHERE medicineId IS NOT NULL")
    fun observeDoses(): Flow<List<EventEntity>>

    @Query("SELECT * FROM medicines WHERE id = :id")
    suspend fun findById(id: String): MedicineEntity?

    @Query("SELECT * FROM events WHERE medicineId = :id")
    suspend fun findDoses(id: String): List<EventEntity>

    @Upsert
    suspend fun upsert(medicine: MedicineEntity)

    @Upsert
    suspend fun upsertDoses(events: List<EventEntity>)

    @Query("DELETE FROM events WHERE id IN (:ids)")
    suspend fun deleteDoses(ids: List<String>)

    /** @param change gets the medicine and its events as they are now, and tells what they should become. */
    @Transaction
    suspend fun save(id: String, change: (MedicineEntity?, List<EventEntity>) -> MedicineChange) {
        val result = change(findById(id), findDoses(id))
        upsert(result.medicine)
        deleteDoses(result.removedDoseIds)
        upsertDoses(result.doses)
    }

    @Query("UPDATE medicines SET remainingHalves = remainingHalves + :halves WHERE id = :id")
    suspend fun addStock(id: String, halves: Int)

    @Query("DELETE FROM events WHERE medicineId = :id")
    suspend fun deleteAllDoses(id: String)

    @Query("DELETE FROM medicines WHERE id = :id")
    suspend fun deleteMedicine(id: String)

    @Transaction
    suspend fun deleteWithDoses(id: String) {
        deleteAllDoses(id)
        deleteMedicine(id)
    }
}

/** @property doses new and changed events. */
class MedicineChange(val medicine: MedicineEntity, val doses: List<EventEntity>, val removedDoseIds: List<String>)
