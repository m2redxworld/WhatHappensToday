package com.m2redx.whtandroid.presentation.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.Gender
import com.m2redx.whtandroid.presentation.eventform.BirthDatePicker
import java.time.LocalDate

@get:StringRes
internal val Gender.label: Int
    get() = when (this) {
        Gender.FEMALE -> R.string.body_female
        Gender.MALE -> R.string.body_male
    }

@Composable
internal fun BodyFields(
    input: BodyInput,
    today: LocalDate,
    onChange: (BodyInput) -> Unit,
    isWeightRequired: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            Text(
                text = stringResource(R.string.body_gender),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Gender.entries.forEach { gender ->
                    // A second tap takes the answer back.
                    FilterChip(
                        selected = input.gender == gender,
                        onClick = { onChange(input.copy(gender = gender.takeIf { it != input.gender })) },
                        label = { Text(stringResource(gender.label)) },
                    )
                }
            }
            if (input.gender == null) {
                Text(
                    text = stringResource(R.string.body_gender_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        BirthDateField(input.birthDate, today, onChange = { onChange(input.copy(birthDate = it)) })
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BodyField(
                value = input.height,
                onValueChange = { onChange(input.copy(height = it)) },
                label = stringResource(R.string.body_height),
                isValid = input.isHeightValid,
                error = stringResource(R.string.body_height_error),
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Number,
            )
            BodyField(
                value = input.weight,
                onValueChange = { onChange(input.copy(weight = it)) },
                label = stringResource(R.string.body_weight),
                isValid = input.isWeightValid && !(isWeightRequired && input.weight.isBlank()),
                error = stringResource(R.string.body_weight_error),
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
            )
        }
    }
}

/** Looks like the fields around it, but is filled in with a calendar. */
@Composable
private fun BirthDateField(date: LocalDate?, today: LocalDate, onChange: (LocalDate?) -> Unit) {
    var isPicking by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val label = stringResource(R.string.body_birth_date)
    val value = date?.toBirthDateText()
    val state = value ?: stringResource(R.string.body_unknown)
    Box {
        OutlinedTextField(
            value = value.orEmpty(),
            onValueChange = {},
            // The whole field is one button, described below.
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {},
            enabled = false,
            label = { Text(label) },
            trailingIcon = if (date == null) ({ Icon(painterResource(R.drawable.ic_event), contentDescription = null) }) else null,
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                // The label sits on the border, so the field starts a little lower.
                .padding(top = 8.dp)
                .clip(MaterialTheme.shapes.medium)
                .clickable(role = Role.Button) {
                    // Otherwise the keyboard comes back over the calendar.
                    focusManager.clearFocus()
                    isPicking = true
                }
                .semantics {
                    contentDescription = label
                    stateDescription = state
                },
        )
        if (date != null) {
            IconButton(
                onClick = { onChange(null) },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 8.dp, end = 4.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.body_birth_date_clear),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (isPicking) BirthDatePicker(date, today, onPick = onChange, onDismiss = { isPicking = false })
}

@Composable
private fun BodyField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isValid: Boolean,
    error: String,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Next,
) = OutlinedTextField(
    value = value,
    onValueChange = { onValueChange(it.take(MAX_LENGTH)) },
    modifier = modifier.fillMaxWidth(),
    label = { Text(label) },
    supportingText = if (isValid) null else ({ Text(error) }),
    isError = !isValid,
    keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
    singleLine = true,
    shape = MaterialTheme.shapes.medium,
)

@Composable
internal fun BodyDialog(body: BodyInfo, onSave: (BodyInfo) -> Unit, onDismiss: () -> Unit) {
    var input by rememberSaveable { mutableStateOf(body.toInput()) }
    val today = LocalDate.now()
    // Weights belong to a day, and are removed there.
    val isWeightRequired = body.weightKg != null
    val edited = input.toBody()?.takeIf { !isWeightRequired || it.weightKg != null }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.body_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                BodyFields(input, today, onChange = { input = it }, isWeightRequired)
            }
        },
        confirmButton = {
            TextButton(onClick = { edited?.let(onSave) }, enabled = edited != null) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private const val MAX_LENGTH = 10

@PreviewLightDark
@Composable
private fun BodyDialogPreview() {
    WhtTheme { BodyDialog(BodyInfo(Gender.FEMALE, heightCm = 170), onSave = {}, onDismiss = {}) }
}
