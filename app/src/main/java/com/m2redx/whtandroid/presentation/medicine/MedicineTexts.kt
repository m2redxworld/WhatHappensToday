package com.m2redx.whtandroid.presentation.medicine

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.domain.model.Medicine

/** For example "5 günlük kaldı". Empty when it is not known. */
@Composable
internal fun daysLeftText(medicine: Medicine): String = when (val days = medicine.daysLeft) {
    null -> ""
    0 -> stringResource(R.string.medicine_none_left)
    else -> stringResource(R.string.medicine_days_left, days)
}

/** Reads "12", "12,5" or "12.5" as halves; null for anything else. */
internal fun String.toHalves(): Int? {
    val (whole, part) = trim().replace('.', ',').split(',').let { it.first() to it.drop(1) }
    val number = whole.toIntOrNull()?.takeIf { it in 0..MAX_PIECES } ?: return null
    return when (part) {
        emptyList<String>(), listOf("0"), listOf("") -> number * 2
        listOf("5") -> number * 2 + 1
        else -> null
    }
}

private const val MAX_PIECES = 9_999
