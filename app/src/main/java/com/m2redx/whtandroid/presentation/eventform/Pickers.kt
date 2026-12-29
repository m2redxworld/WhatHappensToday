package com.m2redx.whtandroid.presentation.eventform

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.time.TurkishLocale
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/** The picker counts days as UTC midnights, whatever the user's zone is. */
private fun LocalDate.toPickerMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun rememberTurkishDateState(create: (selectedMillis: Long?) -> DatePickerState, initial: LocalDate?) =
    // Created directly because the remember function follows the device language.
    rememberSaveable(saver = Saver(save = { it.selectedDateMillis ?: NO_DATE }, restore = { create(it.takeIf { it != NO_DATE }) })) {
        create(initial?.toPickerMillis())
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EventDatePicker(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTurkishDateState(
        create = { DatePickerState(locale = TurkishLocale, initialSelectedDateMillis = it) },
        initial = initial,
    )
    DayPickerDialog(state, onPick, onDismiss)
}

/** Offers only days on which a living person can have been born. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BirthDatePicker(initial: LocalDate?, today: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val years = today.year - MAX_AGE..today.year
    val state = rememberTurkishDateState(
        create = { selected ->
            DatePickerState(
                locale = TurkishLocale,
                initialSelectedDateMillis = selected,
                // Near most birth years, so that the list of years opens close to them.
                initialDisplayedMonthMillis = selected ?: LocalDate.of(USUAL_BIRTH_YEAR, 1, 1).toPickerMillis(),
                yearRange = years,
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= today.toPickerMillis()

                    override fun isSelectableYear(year: Int) = year in years
                },
            )
        },
        // The picker refuses to open on a year that it does not offer.
        initial = initial?.takeIf { it.year in years },
    )
    DayPickerDialog(state, onPick, onDismiss, hint = stringResource(R.string.body_birth_date_hint))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayPickerDialog(
    state: DatePickerState,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    hint: String? = null,
) {
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let {
                        onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    onDismiss()
                },
                enabled = state.selectedDateMillis != null,
            ) {
                Text(stringResource(R.string.action_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) {
        // In landscape the weeks do not all fit.
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(top = 12.dp),
        ) {
            if (hint != null) {
                Text(
                    text = hint,
                    modifier = Modifier.padding(start = 24.dp, top = 12.dp, end = 24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            // The built-in headline ignores the locale above, and the calendar already marks the chosen day.
            DatePicker(state = state, title = null, headline = null, showModeToggle = false)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EventTimePicker(title: String, initial: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
    TimePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onPick(LocalTime.of(state.hour, state.minute))
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.action_ok))
            }
        },
        title = { Text(title) },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) {
        TimePicker(state = state)
    }
}

private const val NO_DATE = Long.MIN_VALUE
private const val MAX_AGE = 119
private const val USUAL_BIRTH_YEAR = 2000
