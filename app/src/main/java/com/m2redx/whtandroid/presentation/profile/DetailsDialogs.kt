package com.m2redx.whtandroid.presentation.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.Activity
import com.m2redx.whtandroid.domain.model.Allergen
import com.m2redx.whtandroid.domain.model.BloodType
import com.m2redx.whtandroid.domain.model.BodyGoal
import com.m2redx.whtandroid.domain.model.Diet
import com.m2redx.whtandroid.domain.model.EatingHabits
import com.m2redx.whtandroid.domain.model.HealthInfo
import com.m2redx.whtandroid.domain.model.WeightAim

@Composable
internal fun BodyGoalDialog(goal: BodyGoal, onSave: (BodyGoal) -> Unit, onDismiss: () -> Unit) {
    var activity by rememberSaveable { mutableStateOf(goal.activity) }
    var aim by rememberSaveable { mutableStateOf(goal.aim) }
    var target by rememberSaveable { mutableStateOf(goal.targetWeightKg?.toWeightText().orEmpty()) }
    val hasTarget = aim == WeightAim.LOSE || aim == WeightAim.GAIN
    val typed = BodyInput(weight = target)
    val isValid = !hasTarget || typed.isWeightValid
    DetailsDialog(
        title = stringResource(R.string.body_goal_title),
        canSave = isValid,
        onSave = { onSave(BodyGoal(activity, aim, if (hasTarget) typed.toBody()?.weightKg else null)) },
        onDismiss = onDismiss,
    ) {
        Choices(stringResource(R.string.body_goal_activity), Activity.entries, { stringResource(it.label) }, activity) {
            activity = it
        }
        activity?.let { Hint(stringResource(it.explanation)) }
        Choices(stringResource(R.string.body_goal_aim), WeightAim.entries, { stringResource(it.label) }, aim) { aim = it }
        if (hasTarget) {
            DetailsField(
                value = target,
                onValueChange = { target = it.take(MAX_NUMBER_LENGTH) },
                label = stringResource(R.string.body_goal_target_field),
                hint = if (isValid) null else stringResource(R.string.body_weight_error),
                isError = !isValid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            )
        }
    }
}

@Composable
internal fun EatingDialog(eating: EatingHabits, onSave: (EatingHabits) -> Unit, onDismiss: () -> Unit) {
    var diet by rememberSaveable { mutableStateOf(eating.diet) }
    var allergens by rememberSaveable { mutableStateOf(eating.allergens) }
    var avoided by rememberSaveable { mutableStateOf(eating.avoided.joinToString()) }
    DetailsDialog(
        title = stringResource(R.string.eating_title),
        onSave = {
            val names = avoided.split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            onSave(EatingHabits(diet, allergens, names))
        },
        onDismiss = onDismiss,
    ) {
        Choices(stringResource(R.string.eating_diet), Diet.entries, { stringResource(it.label) }, diet) { diet = it }
        Column {
            Label(stringResource(R.string.eating_allergens))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Allergen.entries.forEach { allergen ->
                    val isSelected = allergen in allergens
                    FilterChip(
                        selected = isSelected,
                        onClick = { allergens = if (isSelected) allergens - allergen else allergens + allergen },
                        label = { Text(stringResource(allergen.label)) },
                    )
                }
            }
        }
        DetailsField(
            value = avoided,
            onValueChange = { avoided = it.take(MAX_TEXT_LENGTH) },
            label = stringResource(R.string.eating_avoided),
            hint = stringResource(R.string.eating_avoided_hint),
            isSingleLine = false,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        Hint(stringResource(R.string.eating_hint))
    }
}

@Composable
internal fun HealthInfoDialog(health: HealthInfo, onSave: (HealthInfo) -> Unit, onDismiss: () -> Unit) {
    var bloodType by rememberSaveable { mutableStateOf(health.bloodType) }
    var conditions by rememberSaveable { mutableStateOf(health.conditions.orEmpty()) }
    var allergies by rememberSaveable { mutableStateOf(health.allergies.orEmpty()) }
    var name by rememberSaveable { mutableStateOf(health.contactName.orEmpty()) }
    var phone by rememberSaveable { mutableStateOf(health.contactPhone.orEmpty()) }
    val isPhoneValid = phone.isBlank() || phone.count { it.isDigit() } >= MIN_PHONE_DIGITS
    DetailsDialog(
        title = stringResource(R.string.emergency_title),
        canSave = isPhoneValid,
        onSave = {
            onSave(HealthInfo(bloodType, conditions.orNull(), allergies.orNull(), name.orNull(), phone.orNull()))
        },
        onDismiss = onDismiss,
    ) {
        Choices(stringResource(R.string.emergency_blood_type), BloodType.entries, { it.text }, bloodType) {
            bloodType = it
        }
        val sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        DetailsField(
            value = conditions,
            onValueChange = { conditions = it.take(MAX_TEXT_LENGTH) },
            label = stringResource(R.string.emergency_conditions),
            hint = stringResource(R.string.emergency_conditions_hint),
            isSingleLine = false,
            keyboardOptions = sentences,
        )
        DetailsField(
            value = allergies,
            onValueChange = { allergies = it.take(MAX_TEXT_LENGTH) },
            label = stringResource(R.string.emergency_allergies),
            hint = stringResource(R.string.emergency_allergies_hint),
            isSingleLine = false,
            keyboardOptions = sentences,
        )
        Label(stringResource(R.string.emergency_contact))
        DetailsField(
            value = name,
            onValueChange = { name = it.take(MAX_NAME_LENGTH) },
            label = stringResource(R.string.emergency_contact_name),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
        )
        DetailsField(
            value = phone,
            onValueChange = { typed ->
                phone = typed.filter { it in '0'..'9' || it in "+ ()-" }.take(MAX_PHONE_LENGTH)
            },
            label = stringResource(R.string.emergency_contact_phone),
            hint = if (isPhoneValid) null else stringResource(R.string.emergency_phone_error),
            isError = !isPhoneValid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
        )
    }
}

private fun String.orNull() = trim().ifEmpty { null }

@Composable
private fun DetailsDialog(
    title: String,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    canSave: Boolean = true,
    content: @Composable () -> Unit,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
        }
    },
    confirmButton = {
        TextButton(onClick = onSave, enabled = canSave) { Text(stringResource(R.string.action_save)) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
)

@Composable
private fun <T> Choices(
    title: String,
    options: List<T>,
    label: @Composable (T) -> String,
    selected: T?,
    onSelect: (T?) -> Unit,
) = Column {
    Label(title)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            // A second tap takes the answer back.
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option.takeIf { it != selected }) },
                label = { Text(label(option)) },
            )
        }
    }
}

@Composable
private fun DetailsField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardOptions: KeyboardOptions,
    hint: String? = null,
    isError: Boolean = false,
    isSingleLine: Boolean = true,
) = OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = Modifier.fillMaxWidth(),
    label = { Text(label) },
    supportingText = hint?.let { { Text(it) } },
    isError = isError,
    keyboardOptions = keyboardOptions,
    singleLine = isSingleLine,
    shape = MaterialTheme.shapes.medium,
)

@Composable
private fun Label(text: String) = Text(
    text = text,
    modifier = Modifier.semantics { heading() },
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun Hint(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

private const val MAX_NUMBER_LENGTH = 10
private const val MAX_TEXT_LENGTH = 200
private const val MAX_NAME_LENGTH = 50
private const val MAX_PHONE_LENGTH = 20
private const val MIN_PHONE_DIGITS = 3

@PreviewLightDark
@Composable
private fun EatingDialogPreview() {
    WhtTheme { EatingDialog(EatingHabits(Diet.VEGETARIAN, setOf(Allergen.NUTS)), onSave = {}, onDismiss = {}) }
}
