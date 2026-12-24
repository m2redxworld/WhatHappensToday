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
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.Food

/**
 * Asks how much was eaten.
 *
 * @param onSave gets the calories of one portion, or null when left empty, and the number of half portions.
 * @param onRemove null for a new entry.
 */
@Composable
internal fun FoodDialog(
    food: Food,
    initialHalves: Int,
    onSave: (Int?, Int) -> Unit,
    onDismiss: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    var calories by rememberSaveable { mutableStateOf(food.calories?.toString().orEmpty()) }
    var halves by rememberSaveable { mutableIntStateOf(initialHalves) }
    val perPortion = calories.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(food.name) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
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
                OutlinedTextField(
                    value = calories,
                    onValueChange = { typed -> calories = typed.filter { it in '0'..'9' }.take(MAX_DIGITS) },
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .fillMaxWidth(),
                    label = { Text(stringResource(R.string.food_field_calories)) },
                    supportingText = { Text(stringResource(R.string.food_calories_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(perPortion, halves) }) {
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

private const val MAX_HALVES = 40
private const val MAX_DIGITS = 4

@PreviewLightDark
@Composable
private fun FoodDialogPreview() {
    WhtTheme {
        FoodDialog(Food("Simit", "1 adet (100 g)", 290), initialHalves = 3, onSave = { _, _ -> }, onDismiss = {})
    }
}
