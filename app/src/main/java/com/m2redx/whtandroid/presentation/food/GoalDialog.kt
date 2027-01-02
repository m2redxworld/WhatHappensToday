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
import com.m2redx.whtandroid.domain.model.BodyGoal
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.DailyNeed
import com.m2redx.whtandroid.domain.model.NutritionGoal
import com.m2redx.whtandroid.domain.model.SensibleCalories
import com.m2redx.whtandroid.domain.model.SensibleProtein
import com.m2redx.whtandroid.domain.model.WeightAim
import com.m2redx.whtandroid.domain.model.dailyNeed
import com.m2redx.whtandroid.presentation.profile.label
import java.time.LocalDate

/** Asks what to eat in a day. Both can be left empty. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GoalDialog(
    goal: NutritionGoal,
    body: BodyInfo,
    bodyGoal: BodyGoal,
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
                val estimates = Activity.entries.associateWith { body.dailyNeed(bodyGoal.copy(activity = it), today) }
                val anyEstimate = estimates.values.first()
                if (anyEstimate is DailyNeed.Known) {
                    Text(text = stringResource(R.string.goal_estimate), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        estimates.forEach { (activity, estimate) ->
                            AssistChip(
                                onClick = {
                                    val estimated = (estimate as? DailyNeed.Known)?.goal
                                    calories = estimated?.calories?.toString().orEmpty()
                                    protein = estimated?.protein?.toString().orEmpty()
                                },
                                label = { Text(stringResource(activity.label)) },
                            )
                        }
                    }
                    Note(stringResource(anyEstimate.aim.estimateHint))
                } else if (anyEstimate is DailyNeed.Underweight) {
                    Note(stringResource(R.string.need_underweight))
                } else if (anyEstimate is DailyNeed.MissingInfo) {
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
private val WeightAim.estimateHint: Int
    get() = when (this) {
        WeightAim.LOSE -> R.string.goal_estimate_hint_lose
        WeightAim.KEEP -> R.string.goal_estimate_hint
        WeightAim.GAIN -> R.string.goal_estimate_hint_gain
    }

private const val MAX_DIGITS = 4

@PreviewLightDark
@Composable
private fun GoalDialogPreview() {
    WhtTheme { GoalDialog(NutritionGoal(), BodyInfo(), BodyGoal(), LocalDate.of(2026, 12, 24), onSave = {}, onDismiss = {}) }
}
