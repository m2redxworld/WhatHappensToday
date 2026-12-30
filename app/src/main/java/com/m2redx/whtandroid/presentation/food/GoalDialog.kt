package com.m2redx.whtandroid.presentation.food

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.Activity
import com.m2redx.whtandroid.domain.model.BasalMetabolism
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.NutritionGoal
import com.m2redx.whtandroid.domain.model.basalMetabolism
import com.m2redx.whtandroid.domain.model.estimateGoal
import java.time.LocalDate

/** Asks what to eat in a day. Both can be left empty. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GoalDialog(
    goal: NutritionGoal,
    body: BodyInfo,
    today: LocalDate,
    onSave: (NutritionGoal) -> Unit,
    onDismiss: () -> Unit,
) {
    var calories by rememberSaveable { mutableStateOf(goal.calories?.toString().orEmpty()) }
    var protein by rememberSaveable { mutableStateOf(goal.protein?.toString().orEmpty()) }
    val areCaloriesWrong = calories.isNotEmpty() && calories.toIntOrNull() !in SensibleCalories
    val isProteinWrong = protein.isNotEmpty() && protein.toIntOrNull() !in SensibleProtein
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.goal_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GoalField(
                    value = calories,
                    onValueChange = { calories = it },
                    label = R.string.goal_field_calories,
                    error = stringResource(R.string.goal_out_of_range, SensibleCalories.first, SensibleCalories.last)
                        .takeIf { areCaloriesWrong },
                )
                GoalField(
                    value = protein,
                    onValueChange = { protein = it },
                    label = R.string.goal_field_protein,
                    error = stringResource(R.string.goal_out_of_range, SensibleProtein.first, SensibleProtein.last)
                        .takeIf { isProteinWrong },
                    isLast = true,
                )
                val basal = body.basalMetabolism(today)
                val weight = body.weightKg
                if (basal is BasalMetabolism.Known && weight != null) {
                    Text(text = stringResource(R.string.goal_estimate), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Activity.entries.forEach { activity ->
                            AssistChip(
                                onClick = {
                                    val estimate = estimateGoal(basal, weight, activity)
                                    calories = estimate.calories?.coerceIn(SensibleCalories)?.toString().orEmpty()
                                    protein = estimate.protein?.coerceIn(SensibleProtein)?.toString().orEmpty()
                                },
                                label = { Text(stringResource(activity.label)) },
                            )
                        }
                    }
                    Note(stringResource(R.string.goal_estimate_hint))
                } else if (basal is BasalMetabolism.MissingInfo) {
                    Note(stringResource(R.string.goal_no_estimate))
                }
                Note(stringResource(R.string.goal_empty_hint))
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(NutritionGoal(calories.toIntOrNull(), protein.toIntOrNull())) },
                enabled = !areCaloriesWrong && !isProteinWrong,
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun GoalField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes label: Int,
    error: String?,
    isLast: Boolean = false,
) = OutlinedTextField(
    value = value,
    onValueChange = { typed -> onValueChange(typed.filter { it in '0'..'9' }.take(MAX_DIGITS)) },
    modifier = Modifier.fillMaxWidth(),
    label = { Text(stringResource(label)) },
    supportingText = error?.let { { Text(it) } },
    isError = error != null,
    keyboardOptions = KeyboardOptions(
        keyboardType = KeyboardType.Number,
        imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
    ),
    singleLine = true,
    shape = MaterialTheme.shapes.medium,
)

@Composable
private fun Note(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@get:StringRes
private val Activity.label: Int
    get() = when (this) {
        Activity.LOW -> R.string.goal_activity_low
        Activity.MEDIUM -> R.string.goal_activity_medium
        Activity.HIGH -> R.string.goal_activity_high
    }

/** Less than this is not something to aim for without a doctor. */
private val SensibleCalories = 1_200..6_000
private val SensibleProtein = 20..300
private const val MAX_DIGITS = 4

@PreviewLightDark
@Composable
private fun GoalDialogPreview() {
    WhtTheme { GoalDialog(NutritionGoal(), BodyInfo(), LocalDate.of(2026, 12, 24), onSave = {}, onDismiss = {}) }
}
