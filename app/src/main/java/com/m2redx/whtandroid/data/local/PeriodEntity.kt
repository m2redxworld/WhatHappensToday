package com.m2redx.whtandroid.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "periods")
data class PeriodEntity(@PrimaryKey val startDay: Long, val endDay: Long?)
