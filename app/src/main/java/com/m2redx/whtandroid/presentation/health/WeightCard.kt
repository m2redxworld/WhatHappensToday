package com.m2redx.whtandroid.presentation.health

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.EmptyCard
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.domain.health.ProgressPoint
import com.m2redx.whtandroid.domain.model.BodyGoal
import com.m2redx.whtandroid.domain.model.WeightAim
import com.m2redx.whtandroid.domain.model.WeightEntry
import com.m2redx.whtandroid.presentation.profile.BodyInput
import com.m2redx.whtandroid.presentation.profile.toWeightText
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The weight on [date] or the last one before it, and the months that led there.
 *
 * @param onChange gets null to remove the weight of [date].
 */
@Composable
internal fun WeightCard(
    weights: List<WeightEntry>,
    date: LocalDate,
    onChange: (Double?) -> Unit,
    modifier: Modifier = Modifier,
    goal: BodyGoal = BodyGoal(),
) {
    var isEntering by rememberSaveable { mutableStateOf(false) }
    val points = remember(weights, date) {
        weights.filter { it.date in date.minusDays(MAX_DAYS_IN_CHART - 1)..date }.map { ProgressPoint(it.date, it.kilograms) }
    }
    var picked by remember(points) { mutableStateOf<ProgressPoint?>(null) }
    val shown = picked ?: weights.lastOrNull { it.date <= date }?.let { ProgressPoint(it.date, it.kilograms) }
    val ofDate = weights.find { it.date == date }

    if (shown == null) {
        EmptyCard(
            title = stringResource(R.string.weight_title),
            modifier = modifier,
            action = stringResource(R.string.weight_add),
            onClick = { isEntering = true },
        )
    } else {
        CardSection(title = stringResource(R.string.weight_title), modifier = modifier) {
            Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Text(
                    text = stringResource(R.string.body_kg, shown.value.toWeightText()),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                val since = points.firstOrNull()?.takeIf { it.date < shown.date }
                Text(
                    text = listOfNotNull(shown.date.toDayText(), since?.let { changeText(it, shown) })
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                targetText(goal, shown.value)?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // A single point says no more than the number above.
            if (points.size > 1) {
                // Starts with the first weight, so that a short history is not squeezed into a corner.
                val from = minOf(points.first().date, date.minusDays(MIN_DAYS_IN_CHART - 1))
                val days = (ChronoUnit.DAYS.between(from, date) + 1).toInt()
                ProgressChart(
                    points = points,
                    from = from,
                    to = date,
                    isLine = true,
                    selected = shown,
                    onSelect = { picked = it },
                    daysBetweenLabels = maxOf(2, days / 3),
                )
            }
            TextButton(onClick = { isEntering = true }, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(if (ofDate == null) R.string.weight_add else R.string.weight_change))
            }
        }
    }

    if (isEntering) {
        WeightDialog(
            date = date,
            initial = ofDate?.kilograms,
            onChange = {
                isEntering = false
                onChange(it)
            },
            onDismiss = { isEntering = false },
        )
    }
}

@Composable
private fun targetText(goal: BodyGoal, kilograms: Double): String? {
    val target = goal.targetWeightKg ?: return null
    val left = when (goal.aim) {
        WeightAim.LOSE -> kilograms - target
        WeightAim.GAIN -> target - kilograms
        WeightAim.KEEP, null -> return null
    }
    val tenths = (left * 10).roundToInt()
    return if (tenths > 0) {
        stringResource(R.string.weight_target_left, target.toWeightText(), (tenths / 10.0).toWeightText())
    } else {
        stringResource(R.string.weight_target_reached, target.toWeightText())
    }
}

@Composable
private fun changeText(since: ProgressPoint, now: ProgressPoint): String {
    val tenths = ((now.value - since.value) * 10).roundToInt()
    val day = since.date.toDayText()
    if (tenths == 0) return stringResource(R.string.weight_same, day)
    val sign = if (tenths > 0) "+" else "−"
    return stringResource(R.string.weight_since, day, sign + (abs(tenths) / 10.0).toWeightText())
}

@Composable
private fun WeightDialog(date: LocalDate, initial: Double?, onChange: (Double?) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial?.toWeightText().orEmpty()) }
    val isValid = BodyInput(weight = text).isWeightValid
    val weight = BodyInput(weight = text).toBody()?.weightKg
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(date.toDayText()) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(MAX_LENGTH) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.weight_field)) },
                supportingText = if (isValid) null else ({ Text(stringResource(R.string.body_weight_error)) }),
                isError = !isValid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
            )
        },
        confirmButton = {
            TextButton(onClick = { onChange(weight) }, enabled = weight != null) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            Row {
                if (initial != null) {
                    TextButton(onClick = { onChange(null) }) {
                        Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        },
    )
}

private const val MIN_DAYS_IN_CHART = 7L
private const val MAX_DAYS_IN_CHART = 90L
private const val MAX_LENGTH = 6
