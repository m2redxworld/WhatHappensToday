package com.m2redx.whtandroid.presentation.food

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.text.halvesText
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.Macros

/**
 * Asks how much was eaten.
 *
 * @param onSave gets the calories and the nutrients of one portion, null when left empty, and the number of half
 *   portions.
 * @param onRemove null for a new entry.
 * @param warning why the food may not suit the user.
 */
@Composable
internal fun FoodDialog(
    food: Food,
    initialHalves: Int,
    onSave: (Int?, Macros?, Int) -> Unit,
    onDismiss: () -> Unit,
    onRemove: (() -> Unit)? = null,
    warning: String? = null,
) {
    var calories by rememberSaveable { mutableStateOf(food.calories?.toString().orEmpty()) }
    var halves by rememberSaveable { mutableIntStateOf(initialHalves) }
    var carbs by rememberSaveable { mutableStateOf(food.macros?.carbs?.toString().orEmpty()) }
    var protein by rememberSaveable { mutableStateOf(food.macros?.protein?.toString().orEmpty()) }
    var fat by rememberSaveable { mutableStateOf(food.macros?.fat?.toString().orEmpty()) }
    val grams = listOf(carbs, protein, fat).map { it.toIntOrNull() }
    // The chart divides the whole, so one or two of the three would give a wrong picture.
    val isIncomplete = grams.any { it == null } && grams.any { it != null }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(food.name) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (warning != null) {
                    Column {
                        Text(text = warning, color = MaterialTheme.colorScheme.error)
                        Text(
                            text = stringResource(R.string.food_conflict_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                food.portion?.let { Text(stringResource(R.string.food_one_portion, it)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(onClick = { halves-- }, enabled = halves > 1) {
                        Icon(painterResource(R.drawable.ic_remove), stringResource(R.string.food_less))
                    }
                    Text(
                        text = stringResource(R.string.food_portions, halvesText(halves)),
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
                NumberField(
                    value = calories,
                    onValueChange = { calories = it },
                    label = stringResource(R.string.food_field_calories),
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.food_field_macros),
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(
                        value = carbs,
                        onValueChange = { carbs = it },
                        label = stringResource(R.string.food_carbs_short),
                        modifier = Modifier.weight(1f),
                        description = stringResource(R.string.food_carbs),
                    )
                    NumberField(
                        value = protein,
                        onValueChange = { protein = it },
                        label = stringResource(R.string.food_protein),
                        modifier = Modifier.weight(1f),
                    )
                    NumberField(
                        value = fat,
                        onValueChange = { fat = it },
                        label = stringResource(R.string.food_fat),
                        modifier = Modifier.weight(1f),
                        imeAction = ImeAction.Done,
                    )
                }
                Text(
                    text = stringResource(if (isIncomplete) R.string.food_macros_incomplete else R.string.food_values_hint),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodySmall,
                    color = with(MaterialTheme.colorScheme) { if (isIncomplete) error else onSurfaceVariant },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val (c, p, f) = grams
                    val macros = if (c != null && p != null && f != null) Macros(c, p, f) else null
                    onSave(calories.toIntOrNull(), macros, halves)
                },
                enabled = !isIncomplete,
            ) {
                Text(stringResource(if (onRemove == null) R.string.food_add else R.string.action_save))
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
}

/** @param description read aloud instead of a shortened [label]. */
@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    description: String = label,
    imeAction: ImeAction = ImeAction.Next,
) = OutlinedTextField(
    value = value,
    onValueChange = { typed -> onValueChange(typed.filter { it in '0'..'9' }.take(MAX_DIGITS)) },
    modifier = modifier,
    label = {
        Text(
            text = label,
            modifier = if (description == label) Modifier else Modifier.semantics { contentDescription = description },
            maxLines = 1,
        )
    },
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
    singleLine = true,
    shape = MaterialTheme.shapes.medium,
)

private const val MAX_HALVES = 40
private const val MAX_DIGITS = 4

@PreviewLightDark
@Composable
private fun FoodDialogPreview() {
    WhtTheme {
        FoodDialog(Food("Simit", "1 adet (100 g)", 290), initialHalves = 3, onSave = { _, _, _ -> }, onDismiss = {})
    }
}
