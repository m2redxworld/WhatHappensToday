package com.m2redx.whtandroid.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** How much was drunk on a day. */
@Serializable
@Entity(tableName = "water_days")
data class WaterEntity(@PrimaryKey val epochDay: Long, val glasses: Int)
