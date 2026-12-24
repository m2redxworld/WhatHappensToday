package com.m2redx.whtandroid.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.FoodEntry
import com.m2redx.whtandroid.domain.model.Meal
import java.time.LocalDate

/**
 * Holds the food itself, so that a day stays as it was when the list of foods changes.
 *
 * @property id grows with every entry, so it also tells which one was added later.
 * @property key the same for all spellings of the name.
 * @property calories of one portion.
 */
@Entity(tableName = "food_entries", indices = [Index("epochDay"), Index("key")])
data class FoodEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val meal: Meal,
    val name: String,
    val key: String,
    val portion: String?,
    val calories: Int?,
    val halfPortions: Int,
)

fun FoodEntryEntity.toFood() = Food(name, portion, calories)

fun FoodEntryEntity.toDomain() = FoodEntry(id, LocalDate.ofEpochDay(epochDay), meal, toFood(), halfPortions)
