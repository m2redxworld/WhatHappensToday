package com.m2redx.whtandroid.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [EventEntity::class, EventCompletionEntity::class, ShoppingItemEntity::class, ShoppingProductEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class WhtDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao

    abstract fun shoppingDao(): ShoppingDao
}
