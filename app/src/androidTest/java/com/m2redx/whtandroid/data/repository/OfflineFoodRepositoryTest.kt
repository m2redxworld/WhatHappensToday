package com.m2redx.whtandroid.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.m2redx.whtandroid.data.local.WhtDatabase
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.Macros
import com.m2redx.whtandroid.domain.model.Meal
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class OfflineFoodRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, WhtDatabase::class.java).build()
    private val repository = OfflineFoodRepository(database.foodDao())
    private val monday = LocalDate.of(2026, 12, 21)
    private val egg = Food("Yumurta", "1 adet (50 g)", 78, Macros(1, 6, 5))

    @After
    fun closeDatabase() = database.close()

    @Test
    fun entriesBelongToTheirDayAndCanBeChanged() = runTest {
        repository.addEntry(monday, Meal.BREAKFAST, egg, 4)
        repository.addEntry(monday, Meal.SNACK, Food("Kurabiye"), 1)
        repository.addEntry(monday.plusDays(1), Meal.LUNCH, egg, 2)
        suspend fun eaten() = repository.observeEntries(monday, monday).first()
        assertEquals(listOf(Meal.BREAKFAST to 156, Meal.SNACK to null), eaten().map { it.meal to it.calories })

        repository.updateEntry(eaten()[1].id, calories = 61, macros = Macros(8, 1, 3), halfPortions = 3)
        repository.removeEntry(eaten()[0].id)
        assertEquals(listOf(Food("Kurabiye", null, 61, Macros(8, 1, 3)) to 92), eaten().map { it.food to it.calories })
        assertEquals(2, repository.observeEntries(monday, monday.plusDays(1)).first().size)
    }

    @Test
    fun usedFoodsAreListedOnceAsLastEntered() = runTest {
        repository.addEntry(monday, Meal.BREAKFAST, egg, 2)
        repository.addEntry(monday, Meal.LUNCH, Food("Ayran", null, 75), 2)
        repository.addEntry(monday, Meal.DINNER, egg.copy(name = "YUMURTA", calories = 90), 2)

        val used = repository.observeUsedFoods().first()

        assertEquals(listOf(egg.copy(name = "YUMURTA", calories = 90), Food("Ayran", null, 75)), used)
    }
}
