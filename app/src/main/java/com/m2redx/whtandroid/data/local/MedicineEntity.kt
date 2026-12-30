package com.m2redx.whtandroid.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** The times to take it are those of the events with this [id] as their medicine. */
@Serializable
@Entity(tableName = "medicines")
data class MedicineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val halvesPerDose: Int,
    val remainingHalves: Int?,
    val createdAt: Long,
)
