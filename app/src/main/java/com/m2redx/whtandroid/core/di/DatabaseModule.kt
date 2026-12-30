package com.m2redx.whtandroid.core.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.m2redx.whtandroid.data.local.EventDao
import com.m2redx.whtandroid.data.local.FoodDao
import com.m2redx.whtandroid.data.local.MedicineDao
import com.m2redx.whtandroid.data.local.PeriodDao
import com.m2redx.whtandroid.data.local.PetDao
import com.m2redx.whtandroid.data.local.SearchDao
import com.m2redx.whtandroid.data.local.ShoppingDao
import com.m2redx.whtandroid.data.local.WaterDao
import com.m2redx.whtandroid.data.local.WeightDao
import com.m2redx.whtandroid.data.local.WhtDatabase
import com.m2redx.whtandroid.data.local.WorkoutDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseModule {

    /** Empty in release builds; debug builds add one that inserts sample events. */
    @Multibinds
    abstract fun databaseCallbacks(): Set<RoomDatabase.Callback>

    companion object {
        @Provides
        @Singleton
        fun provideDatabase(
            @ApplicationContext context: Context,
            callbacks: Set<@JvmSuppressWildcards RoomDatabase.Callback>,
        ): WhtDatabase = Room.databaseBuilder(context, WhtDatabase::class.java, "wht.db")
            .apply { callbacks.forEach(::addCallback) }
            .build()

        @Provides
        fun provideEventDao(database: WhtDatabase): EventDao = database.eventDao()

        @Provides
        fun provideShoppingDao(database: WhtDatabase): ShoppingDao = database.shoppingDao()

        @Provides
        fun provideWorkoutDao(database: WhtDatabase): WorkoutDao = database.workoutDao()

        @Provides
        fun provideFoodDao(database: WhtDatabase): FoodDao = database.foodDao()

        @Provides
        fun providePetDao(database: WhtDatabase): PetDao = database.petDao()

        @Provides
        fun provideSearchDao(database: WhtDatabase): SearchDao = database.searchDao()

        @Provides
        fun provideWaterDao(database: WhtDatabase): WaterDao = database.waterDao()

        @Provides
        fun provideWeightDao(database: WhtDatabase): WeightDao = database.weightDao()

        @Provides
        fun provideMedicineDao(database: WhtDatabase): MedicineDao = database.medicineDao()

        @Provides
        fun providePeriodDao(database: WhtDatabase): PeriodDao = database.periodDao()
    }
}
