package com.m2redx.whtandroid.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.m2redx.whtandroid.domain.model.Pet
import com.m2redx.whtandroid.domain.model.PetKind
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "pets")
data class PetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: PetKind,
    val createdAt: Long,
)

fun PetEntity.toDomain() = Pet(id, name, kind)
