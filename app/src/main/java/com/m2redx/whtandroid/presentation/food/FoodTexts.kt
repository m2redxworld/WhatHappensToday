package com.m2redx.whtandroid.presentation.food

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.domain.model.FoodEntry
import com.m2redx.whtandroid.domain.model.Meal

@get:StringRes
internal val Meal.label: Int
    get() = when (this) {
        Meal.BREAKFAST -> R.string.food_breakfast
        Meal.LUNCH -> R.string.food_lunch
        Meal.DINNER -> R.string.food_dinner
        Meal.SNACK -> R.string.food_snack
    }

/** Writes 3 halves as "1,5". */
internal fun halvesText(halves: Int): String = if (halves % 2 == 0) "${halves / 2}" else "${halves / 2},5"

@Composable
internal fun caloriesText(calories: Int?): String =
    if (calories == null) stringResource(R.string.food_calories_unknown) else stringResource(R.string.food_calories, calories)

@Composable
internal fun amountText(entry: FoodEntry): String {
    val portion = entry.food.portion
    return when {
        portion == null -> stringResource(R.string.food_portions, halvesText(entry.halfPortions))
        entry.halfPortions == 2 -> portion
        else -> stringResource(R.string.food_times_portion, halvesText(entry.halfPortions), portion)
    }
}
