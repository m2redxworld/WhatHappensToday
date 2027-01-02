package com.m2redx.whtandroid.presentation.food

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.time.TurkishLocale
import com.m2redx.whtandroid.domain.food.Ingredient
import com.m2redx.whtandroid.domain.food.conflictWith
import com.m2redx.whtandroid.domain.model.EatingHabits

/** Null when nothing in the name of the food speaks against it. */
@Composable
internal fun conflictText(habits: EatingHabits, food: String): String? {
    val conflict = habits.conflictWith(food) ?: return null
    val reasons = conflict.ingredients.sorted().map { stringResource(it.label) } + conflict.avoided
    return stringResource(R.string.food_conflict, reasons.joinToString { it.lowercase(TurkishLocale) })
}

@get:StringRes
private val Ingredient.label: Int
    get() = when (this) {
        Ingredient.MEAT -> R.string.ingredient_meat
        Ingredient.FISH -> R.string.ingredient_fish
        Ingredient.MILK -> R.string.ingredient_milk
        Ingredient.EGG -> R.string.ingredient_egg
        Ingredient.HONEY -> R.string.ingredient_honey
        Ingredient.GLUTEN -> R.string.ingredient_gluten
        Ingredient.NUTS -> R.string.ingredient_nuts
        Ingredient.PEANUT -> R.string.ingredient_peanut
        Ingredient.SESAME -> R.string.ingredient_sesame
        Ingredient.SOY -> R.string.ingredient_soy
    }
