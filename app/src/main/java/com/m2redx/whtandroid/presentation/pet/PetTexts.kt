package com.m2redx.whtandroid.presentation.pet

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.time.toDateText
import com.m2redx.whtandroid.core.time.toDayName
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toShortDayName
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.core.time.withPossessive
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.PetCare
import com.m2redx.whtandroid.domain.model.PetKind
import com.m2redx.whtandroid.domain.model.RecurrenceRule
import java.time.Instant
import java.time.MonthDay
import java.time.ZoneId

@get:StringRes
internal val PetKind.label: Int
    get() = when (this) {
        PetKind.CAT -> R.string.pet_cat
        PetKind.DOG -> R.string.pet_dog
        PetKind.BIRD -> R.string.pet_bird
        PetKind.FISH -> R.string.pet_fish
        PetKind.RABBIT -> R.string.pet_rabbit
        PetKind.OTHER -> R.string.pet_other
    }

@get:StringRes
internal val PetCare.label: Int
    get() = when (this) {
        PetCare.FEED -> R.string.pet_care_feed
        PetCare.WALK -> R.string.pet_care_walk
        PetCare.WATER -> R.string.pet_care_water
        PetCare.LITTER -> R.string.pet_care_litter
        PetCare.CLEAN -> R.string.pet_care_clean
        PetCare.BRUSH -> R.string.pet_care_brush
        PetCare.MEDICINE -> R.string.pet_care_medicine
        PetCare.VET -> R.string.pet_care_vet
    }

/** Such as "Her gün, 08:00". */
@Composable
internal fun scheduleText(event: Event): String {
    val start = event.startAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.of(event.timezone)) }
        ?: return stringResource(R.string.pet_no_date)
    val day = event.recurrence?.let { recurrenceText(it) } ?: start.toLocalDate().toDayText()
    return if (event.isAllDay) day else "$day, ${start.toLocalTime().toTimeText()}"
}

@Composable
internal fun recurrenceText(rule: RecurrenceRule): String = when (rule) {
    RecurrenceRule.Daily -> stringResource(R.string.form_repeat_daily)
    is RecurrenceRule.Weekly ->
        rule.days.singleOrNull()?.toDayName() ?: rule.days.sorted().joinToString { it.toShortDayName() }
    is RecurrenceRule.Monthly -> stringResource(R.string.form_repeat_every_month, rule.day.withPossessive())
    is RecurrenceRule.Yearly ->
        stringResource(R.string.form_repeat_every_year, MonthDay.of(rule.month, rule.day).toDateText())
}
