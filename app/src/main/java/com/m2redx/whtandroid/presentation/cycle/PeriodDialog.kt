package com.m2redx.whtandroid.presentation.cycle

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.domain.model.Period
import com.m2redx.whtandroid.presentation.eventform.EventDatePicker
import java.time.LocalDate

private enum class PeriodField { START, END }

/** @param initial null for a new one. */
@Composable
internal fun PeriodDialog(
    initial: Period?,
    today: LocalDate,
    canSave: (Period) -> Boolean,
    onSave: (Period) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var start by rememberSaveable { mutableStateOf(initial?.start ?: today) }
    var end by rememberSaveable { mutableStateOf(initial?.end) }
    var picking by rememberSaveable { mutableStateOf<PeriodField?>(null) }
    val period = Period(start, end)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.cycle_add_title else R.string.cycle_edit_title)) },
        text = {
            Column {
                DateRow(stringResource(R.string.cycle_first_day), start.toDayText()) { picking = PeriodField.START }
                DateRow(stringResource(R.string.cycle_last_day), end?.toDayText() ?: stringResource(R.string.rhythm_add)) {
                    picking = PeriodField.END
                }
                if (!canSave(period)) {
                    Text(
                        text = stringResource(R.string.cycle_cannot_save),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(period) }, enabled = canSave(period)) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            if (initial != null) TextButton(onClick = onRemove) { Text(stringResource(R.string.action_delete)) }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
    when (picking) {
        PeriodField.START -> EventDatePicker(start, onPick = { start = it }, onDismiss = { picking = null })
        PeriodField.END -> EventDatePicker(end ?: start, onPick = { end = it }, onDismiss = { picking = null })
        null -> Unit
    }
}

@Composable
private fun DateRow(label: String, value: String, onClick: () -> Unit) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.small)
        .clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 48.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(text = label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    Text(text = value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}
