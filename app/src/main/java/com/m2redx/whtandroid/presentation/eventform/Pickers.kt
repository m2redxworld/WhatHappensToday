package com.m2redx.whtandroid.presentation.eventform

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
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

@OptIn(ExperimentalMaterial3Api::class)
private fun turkishDateState(selectedMillis: Long?) =
    DatePickerState(locale = TurkishLocale, initialSelectedDateMillis = selectedMillis)

@OptIn(ExperimentalMaterial3Api::class)
private val DateStateSaver = Saver<DatePickerState, Long>(
    save = { it.selectedDateMillis },
    restore = { turkishDateState(it) },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EventDatePicker(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    // Created directly because the remember function follows the device language.
    val state = rememberSaveable(saver = DateStateSaver) {
        // The picker counts days as UTC midnights, whatever the user's zone is.
        val millis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        turkishDateState(millis)
    }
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
            ) {
                Text(stringResource(R.string.action_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) {
        // The built-in headline ignores the locale above, and the calendar already marks the chosen day.
        DatePicker(
            state = state,
            // In landscape the weeks do not all fit.
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(top = 12.dp),
            title = null,
            headline = null,
            showModeToggle = false,
        )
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
