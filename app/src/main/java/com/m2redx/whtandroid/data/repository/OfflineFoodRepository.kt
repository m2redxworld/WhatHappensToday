package com.m2redx.whtandroid.data.repository

import com.m2redx.whtandroid.data.local.FoodDao
import com.m2redx.whtandroid.data.local.FoodEntryEntity
import com.m2redx.whtandroid.data.local.toDomain
import com.m2redx.whtandroid.data.local.toFood
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.FoodEntry
import com.m2redx.whtandroid.domain.model.Macros
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.domain.nameKey
import com.m2redx.whtandroid.domain.repository.FoodRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class OfflineFoodRepository @Inject constructor(private val dao: FoodDao) : FoodRepository {

    override fun observeEntries(from: LocalDate, to: LocalDate): Flow<List<FoodEntry>> =
        dao.observeEntries(from.toEpochDay(), to.toEpochDay()).map { rows -> rows.map { it.toDomain() } }

    override fun observeUsedFoods(): Flow<List<Food>> = dao.observeLatest().map { rows -> rows.map { it.toFood() } }

    override suspend fun addEntry(date: LocalDate, meal: Meal, food: Food, halfPortions: Int) = dao.insert(
        FoodEntryEntity(
            epochDay = date.toEpochDay(),
            meal = meal,
            name = food.name,
            key = nameKey(food.name),
            portion = food.portion,
            calories = food.calories,
            halfPortions = halfPortions,
            carbs = food.macros?.carbs,
            protein = food.macros?.protein,
            fat = food.macros?.fat,
        ),
    )

    override suspend fun updateEntry(id: Long, calories: Int?, macros: Macros?, halfPortions: Int) =
        dao.update(id, calories, macros?.carbs, macros?.protein, macros?.fat, halfPortions)

    override suspend fun removeEntry(id: Long) = dao.delete(id)
}
