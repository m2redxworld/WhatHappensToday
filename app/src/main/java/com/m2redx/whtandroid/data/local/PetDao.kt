package com.m2redx.whtandroid.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.m2redx.whtandroid.domain.model.PetKind
import kotlinx.coroutines.flow.Flow

@Dao
interface PetDao {

    @Query("SELECT * FROM pets ORDER BY createdAt")
    fun observePets(): Flow<List<PetEntity>>

    @Query("SELECT * FROM events WHERE petId = :petId ORDER BY createdAt")
    fun observeCares(petId: String): Flow<List<EventEntity>>

    @Query("SELECT * FROM pets WHERE id = :id")
    suspend fun findById(id: String): PetEntity?

    @Insert
    suspend fun insert(pet: PetEntity)

    @Query("UPDATE pets SET name = :name, kind = :kind WHERE id = :id")
    suspend fun update(id: String, name: String, kind: PetKind)

    @Query("UPDATE events SET title = replace(title, :from, :to) WHERE petId = :petId")
    suspend fun renameInCares(petId: String, from: String, to: String)

    @Transaction
    suspend fun save(pet: PetEntity) {
        val existing = findById(pet.id)
        if (existing == null) {
            insert(pet)
        } else {
            update(pet.id, pet.name, pet.kind)
            if (existing.name != pet.name) renameInCares(pet.id, existing.name, pet.name)
        }
    }

    @Query("DELETE FROM events WHERE petId = :petId")
    suspend fun deleteCares(petId: String)

    @Query("DELETE FROM pets WHERE id = :id")
    suspend fun deletePet(id: String)

    @Transaction
    suspend fun deleteWithCares(id: String) {
        deleteCares(id)
        deletePet(id)
    }
}
