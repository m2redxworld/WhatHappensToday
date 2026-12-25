package com.m2redx.whtandroid.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "weights")
data class WeightEntity(@PrimaryKey val epochDay: Long, val kilograms: Double)
