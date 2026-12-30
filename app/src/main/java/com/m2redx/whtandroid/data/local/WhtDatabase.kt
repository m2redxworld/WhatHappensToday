package com.m2redx.whtandroid.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        EventEntity::class,
        EventCompletionEntity::class,
        ShoppingItemEntity::class,
        ShoppingProductEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSetEntity::class,
        FoodEntryEntity::class,
        PetEntity::class,
        WeightEntity::class,
        PeriodEntity::class,
        WaterEntity::class,
        MedicineEntity::class,
        WorkoutTemplateEntity::class,
        WorkoutTemplateExerciseEntity::class,
    ],
    version = 10,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9),
        AutoMigration(from = 9, to = 10),
    ],
)
abstract class WhtDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao

    abstract fun shoppingDao(): ShoppingDao

    abstract fun workoutDao(): WorkoutDao

    abstract fun foodDao(): FoodDao

    abstract fun petDao(): PetDao

    abstract fun weightDao(): WeightDao

    abstract fun periodDao(): PeriodDao

    abstract fun waterDao(): WaterDao

    abstract fun medicineDao(): MedicineDao

    abstract fun searchDao(): SearchDao

    abstract fun backupDao(): BackupDao
}
