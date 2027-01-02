package com.m2redx.whtandroid.presentation.profile

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.time.toShortDayName
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.Activity
import com.m2redx.whtandroid.domain.model.Allergen
import com.m2redx.whtandroid.domain.model.DayRhythm
import com.m2redx.whtandroid.domain.model.Diet
import com.m2redx.whtandroid.domain.model.WeightAim
import java.time.DayOfWeek
import java.time.LocalTime

@get:StringRes
internal val Activity.label: Int
    get() = when (this) {
        Activity.LOW -> R.string.goal_activity_low
        Activity.MEDIUM -> R.string.goal_activity_medium
        Activity.HIGH -> R.string.goal_activity_high
    }

@get:StringRes
internal val Activity.explanation: Int
    get() = when (this) {
        Activity.LOW -> R.string.activity_low_hint
        Activity.MEDIUM -> R.string.activity_medium_hint
        Activity.HIGH -> R.string.activity_high_hint
    }

@get:StringRes
internal val WeightAim.label: Int
    get() = when (this) {
        WeightAim.LOSE -> R.string.aim_lose
        WeightAim.KEEP -> R.string.aim_keep
        WeightAim.GAIN -> R.string.aim_gain
    }

@get:StringRes
internal val Diet.label: Int
    get() = when (this) {
        Diet.PESCATARIAN -> R.string.diet_pescatarian
        Diet.VEGETARIAN -> R.string.diet_vegetarian
        Diet.VEGAN -> R.string.diet_vegan
    }

@get:StringRes
internal val Allergen.label: Int
    get() = when (this) {
        Allergen.GLUTEN -> R.string.ingredient_gluten
        Allergen.MILK -> R.string.ingredient_milk
        Allergen.EGG -> R.string.ingredient_egg
        Allergen.NUTS -> R.string.ingredient_nuts
        Allergen.PEANUT -> R.string.ingredient_peanut
        Allergen.FISH -> R.string.ingredient_fish
        Allergen.SESAME -> R.string.ingredient_sesame
        Allergen.SOY -> R.string.ingredient_soy
    }

/** Such as "07:30–23:00"; a time that is not known is a question mark. Null when neither is. */
internal fun spanText(from: LocalTime?, to: LocalTime?): String? =
    if (from == null && to == null) null else "${from?.toTimeText() ?: "?"}–${to?.toTimeText() ?: "?"}"

internal fun DayRhythm.mealsText(): String? =
    listOfNotNull(breakfast, lunch, dinner).joinToString { it.toTimeText() }.ifEmpty { null }

@Composable
internal fun DayRhythm.workText(): String? {
    if (workDays.isEmpty()) return null
    val days = when (workDays) {
        Weekdays -> stringResource(R.string.rhythm_weekdays)
        DayOfWeek.entries.toSet() -> stringResource(R.string.rhythm_every_day)
        else -> workDays.sorted().joinToString { it.toShortDayName() }
    }
    return listOfNotNull(days, spanText(workStart, workEnd)).joinToString(" ")
}

private val Weekdays = DayOfWeek.entries.toSet() - setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
