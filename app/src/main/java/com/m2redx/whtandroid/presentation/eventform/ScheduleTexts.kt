package com.m2redx.whtandroid.presentation.eventform

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toFullDateText
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.RecurrenceRule
import com.m2redx.whtandroid.presentation.pet.recurrenceText
import com.m2redx.whtandroid.presentation.relativeDayText
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Such as "Yarın, 18:00", "Her Pazartesi, 18:00–19:00" or "29 Aralık Salı, tüm gün". */
@Composable
internal fun scheduleText(form: EventForm, today: LocalDate = LocalDate.now(form.zone)): String {
    val date = form.firstDate ?: return stringResource(R.string.form_undated)
    val day = when (val rule = form.recurrence) {
        null -> when {
            ChronoUnit.DAYS.between(today, date) in -1..1 -> relativeDayText(date, today)
            date.year == today.year -> date.toDayText()
            else -> date.toFullDateText()
        }
        else -> repeatText(rule)
    }
    val start = form.startTime?.toTimeText()
    val end = form.endTime?.toTimeText()
    val time = when {
        start == null -> stringResource(R.string.form_all_day)
        end == null -> start
        else -> stringResource(R.string.form_time_range, start, end)
    }
    return "$day, $time"
}

/** Such as "Her gün", "Her Pazartesi" or "Her ayın 15’i". */
@Composable
internal fun repeatText(rule: RecurrenceRule): String =
    if (rule is RecurrenceRule.Weekly) stringResource(R.string.form_repeat_every, recurrenceText(rule)) else recurrenceText(rule)
