package com.m2redx.whtandroid.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.m2redx.whtandroid.R
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** For example "Yarın" or "3 gün önce". */
@Composable
internal fun relativeDayText(date: LocalDate, today: LocalDate): String =
    when (val days = ChronoUnit.DAYS.between(today, date).toInt()) {
        0 -> stringResource(R.string.nav_today)
        -1 -> stringResource(R.string.day_yesterday)
        1 -> stringResource(R.string.day_tomorrow)
        else -> stringResource(if (days < 0) R.string.day_days_ago else R.string.day_days_later, abs(days))
    }
