package com.m2redx.whtandroid.presentation.medicine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.Medicine
import com.m2redx.whtandroid.presentation.eventform.EventTimePicker
import com.m2redx.whtandroid.core.text.halvesText
import java.time.LocalTime

/**
 * @param medicine null for a new one.
 * @param onRemove null for a new one.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MedicineDialog(
    medicine: Medicine?,
    onSave: (MedicineInput) -> Unit,
    onDismiss: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    var name by rememberSaveable { mutableStateOf(medicine?.name.orEmpty()) }
    var halves by rememberSaveable { mutableIntStateOf(medicine?.halvesPerDose ?: 2) }
    var remaining by rememberSaveable { mutableStateOf(medicine?.remainingHalves?.let(::halvesText).orEmpty()) }
    var times by rememberSaveable(stateSaver = TimesSaver) { mutableStateOf(medicine?.times ?: listOf(LocalTime.of(9, 0))) }
    var isAddingTime by rememberSaveable { mutableStateOf(false) }
    val remainingHalves = remaining.toHalves()
    val isRemainingWrong = remaining.isNotBlank() && remainingHalves == null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (medicine == null) R.string.medicine_add else R.string.medicine_edit)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.medicine_field_name)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                )
                Text(text = stringResource(R.string.medicine_field_times), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    times.forEach { time ->
                        val description = stringResource(R.string.medicine_remove_time, time.toTimeText())
                        InputChip(
                            selected = false,
                            onClick = { times = times - time },
                            label = { Text(time.toTimeText(), modifier = Modifier.clearAndSetSemantics {}) },
                            modifier = Modifier.semantics { contentDescription = description },
                            trailingIcon = {
                                Icon(painterResource(R.drawable.ic_close), contentDescription = null, Modifier.size(16.dp))
                            },
                        )
                    }
                    AssistChip(
                        onClick = { isAddingTime = true },
                        label = { Text(stringResource(R.string.medicine_add_time)) },
                        leadingIcon = {
                            Icon(painterResource(R.drawable.ic_add), contentDescription = null, Modifier.size(16.dp))
                        },
                    )
                }
                Text(text = stringResource(R.string.medicine_field_dose), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(onClick = { halves-- }, enabled = halves > 1) {
                        Icon(painterResource(R.drawable.ic_remove), stringResource(R.string.food_less))
                    }
                    Text(
                        text = stringResource(R.string.medicine_pieces, halvesText(halves)),
                        modifier = Modifier
                            .weight(1f)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    FilledTonalIconButton(onClick = { halves++ }, enabled = halves < MAX_HALVES) {
                        Icon(painterResource(R.drawable.ic_add), stringResource(R.string.food_more))
                    }
                }
                PiecesField(
                    value = remaining,
                    onValueChange = { remaining = it },
                    label = stringResource(R.string.medicine_field_remaining),
                    isError = isRemainingWrong,
                    hint = stringResource(R.string.medicine_remaining_hint),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(MedicineInput(name, halves, remainingHalves, times.toSet())) },
                enabled = name.isNotBlank() && times.isNotEmpty() && !isRemainingWrong,
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            if (onRemove != null) {
                TextButton(onClick = onRemove) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            } else {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        },
    )
    if (isAddingTime) {
        EventTimePicker(
            title = stringResource(R.string.medicine_add_time),
            // Often twelve hours after the first.
            initial = times.firstOrNull()?.plusHours(12) ?: LocalTime.of(9, 0),
            onPick = { times = (times + it).distinct().sorted() },
            onDismiss = { isAddingTime = false },
        )
    }
}

/** @param onAdd gets the number of halves in the new box. */
@Composable
internal fun RefillDialog(medicine: Medicine, onAdd: (Int) -> Unit, onDismiss: () -> Unit) {
    var added by rememberSaveable { mutableStateOf("") }
    val halves = added.toHalves()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(medicine.name) },
        text = {
            PiecesField(
                value = added,
                onValueChange = { added = it },
                label = stringResource(R.string.medicine_field_refill),
                isError = added.isNotBlank() && halves == null,
                hint = stringResource(R.string.medicine_refill_hint),
            )
        },
        confirmButton = {
            TextButton(onClick = { halves?.let(onAdd) }, enabled = halves != null && halves > 0) {
                Text(stringResource(R.string.food_add))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun PiecesField(value: String, onValueChange: (String) -> Unit, label: String, isError: Boolean, hint: String) =
    OutlinedTextField(
        value = value,
        onValueChange = { typed -> onValueChange(typed.filter { it.isDigit() || it in ",." }.take(MAX_DIGITS)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        supportingText = { Text(if (isError) stringResource(R.string.medicine_pieces_wrong) else hint) },
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
    )

private val TimesSaver = listSaver<List<LocalTime>, Int>(
    save = { times -> times.map { it.toSecondOfDay() } },
    restore = { saved -> saved.map { LocalTime.ofSecondOfDay(it.toLong()) } },
)

private const val MAX_NAME_LENGTH = 40
private const val MAX_HALVES = 20
private const val MAX_DIGITS = 6

@PreviewLightDark
@Composable
private fun MedicineDialogPreview() {
    WhtTheme { MedicineDialog(medicine = null, onSave = {}, onDismiss = {}) }
}
