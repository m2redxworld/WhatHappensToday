package com.m2redx.whtandroid.presentation.suggestion

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.time.toDayName
import com.m2redx.whtandroid.core.time.toShortDayName
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.DayRhythm
import com.m2redx.whtandroid.domain.model.WaterGoals
import com.m2redx.whtandroid.presentation.eventform.EventTimePicker
import java.time.DayOfWeek
import java.time.LocalTime

private enum class RhythmTime(
    @param:StringRes val label: Int,
    /** Where the clock starts when nothing is known. */
    val usual: LocalTime,
    val get: (DayRhythm) -> LocalTime?,
    val set: DayRhythm.(LocalTime?) -> DayRhythm,
) {
    WAKE_UP(R.string.rhythm_wake_up, LocalTime.of(7, 30), { it.wakeUp }, { copy(wakeUp = it) }),
    BREAKFAST(R.string.rhythm_breakfast, LocalTime.of(8, 0), { it.breakfast }, { copy(breakfast = it) }),
    LUNCH(R.string.rhythm_lunch, LocalTime.of(12, 30), { it.lunch }, { copy(lunch = it) }),
    DINNER(R.string.rhythm_dinner, LocalTime.of(19, 0), { it.dinner }, { copy(dinner = it) }),
    WORK_START(R.string.rhythm_work_start, LocalTime.of(9, 0), { it.workStart }, { copy(workStart = it) }),
    WORK_END(R.string.rhythm_work_end, LocalTime.of(18, 0), { it.workEnd }, { copy(workEnd = it) }),
    BEDTIME(R.string.rhythm_bedtime, LocalTime.of(23, 0), { it.bedtime }, { copy(bedtime = it) }),
}

@Composable
internal fun RhythmCard(
    rhythm: DayRhythm,
    onChange: (DayRhythm) -> Unit,
    modifier: Modifier = Modifier,
    asksMedicines: Boolean = true,
) {
    var picking by rememberSaveable { mutableStateOf<RhythmTime?>(null) }
    var isNamingMedicines by rememberSaveable { mutableStateOf(false) }
    CardSection(title = stringResource(R.string.rhythm_title), modifier = modifier) {
        Column {
            val timeRow = @Composable { time: RhythmTime ->
                ValueRow(
                    label = stringResource(time.label),
                    value = time.get(rhythm)?.toTimeText(),
                    onClick = { picking = time },
                    onClear = { onChange(time.set(rhythm, null)) },
                )
            }
            (RhythmTime.entries - WorkTimes).forEach { timeRow(it) }
            Text(
                text = stringResource(R.string.rhythm_work_days),
                modifier = Modifier.padding(top = 10.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DayOfWeek.entries.forEach { day ->
                    val isSelected = day in rhythm.workDays
                    val name = day.toDayName()
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onChange(rhythm.copy(workDays = with(rhythm) { if (isSelected) workDays - day else workDays + day }))
                        },
                        label = {
                            Text(day.toShortDayName(), modifier = Modifier.semantics { contentDescription = name })
                        },
                    )
                }
            }
            // Hours say nothing without the days.
            if (rhythm.workDays.isNotEmpty()) WorkTimes.forEach { timeRow(it) }
            if (asksMedicines) {
                ValueRow(
                    label = stringResource(R.string.rhythm_medicines),
                    value = rhythm.medicines.joinToString().ifEmpty { null },
                    onClick = { isNamingMedicines = true },
                    onClear = { onChange(rhythm.copy(medicines = emptyList())) },
                )
            }
            Text(
                text = stringResource(R.string.rhythm_water),
                modifier = Modifier.padding(top = 10.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WaterGoals.forEach { glasses ->
                    // A second tap takes the answer back.
                    FilterChip(
                        selected = rhythm.waterGlasses == glasses,
                        onClick = {
                            onChange(rhythm.copy(waterGlasses = glasses.takeIf { it != rhythm.waterGlasses }))
                        },
                        label = { Text(stringResource(R.string.rhythm_glasses, glasses)) },
                    )
                }
            }
        }
    }

    picking?.let { time ->
        EventTimePicker(
            title = stringResource(time.label),
            initial = time.get(rhythm) ?: time.usual,
            onPick = { onChange(time.set(rhythm, it)) },
            onDismiss = { picking = null },
        )
    }
    if (isNamingMedicines) {
        MedicineDialog(
            initial = rhythm.medicines,
            onSave = {
                isNamingMedicines = false
                onChange(rhythm.copy(medicines = it))
            },
            onDismiss = { isNamingMedicines = false },
        )
    }
}

private val WorkTimes = listOf(RhythmTime.WORK_START, RhythmTime.WORK_END)

/** @param value null while it is not known. */
@Composable
private fun ValueRow(label: String, value: String?, onClick: () -> Unit, onClear: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = value ?: stringResource(R.string.rhythm_add),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End,
            )
        }
        if (value != null) {
            IconButton(onClick = onClear) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.rhythm_clear, label))
            }
        }
    }
}

@Composable
private fun MedicineDialog(initial: List<String>, onSave: (List<String>) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial.joinToString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rhythm_medicines)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(MAX_LENGTH) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.rhythm_medicines_field)) },
                supportingText = { Text(stringResource(R.string.rhythm_medicines_hint)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.medium,
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private const val MAX_LENGTH = 200
