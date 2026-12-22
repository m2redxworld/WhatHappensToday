package com.m2redx.whtandroid.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [EventEntity::class, EventCompletionEntity::class],
    version = 1,
)
abstract class WhtDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao
}
