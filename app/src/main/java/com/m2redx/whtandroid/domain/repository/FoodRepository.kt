package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.FoodEntry
import com.m2redx.whtandroid.domain.model.Macros
import com.m2redx.whtandroid.domain.model.Meal
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface FoodRepository {

    /** Everything eaten from [from] to [to], both inclusive, in the order it was added. */
    fun observeEntries(from: LocalDate, to: LocalDate): Flow<List<FoodEntry>>

    /** What the user has eaten before, as it was last entered, most recent first. */
    fun observeUsedFoods(): Flow<List<Food>>

    suspend fun addEntry(date: LocalDate, meal: Meal, food: Food, halfPortions: Int)

    suspend fun updateEntry(id: Long, calories: Int?, macros: Macros?, halfPortions: Int)

    suspend fun removeEntry(id: Long)
}
