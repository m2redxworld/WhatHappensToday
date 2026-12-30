package com.m2redx.whtandroid.presentation.workout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.domain.model.WorkoutTemplate

/** Workouts to start from with one tap. */
@Composable
internal fun TemplatesCard(
    templates: List<WorkoutTemplate>,
    onPick: (WorkoutTemplate) -> Unit,
    onRemove: (WorkoutTemplate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var removedId by rememberSaveable { mutableStateOf<Long?>(null) }
    CardSection(title = stringResource(R.string.template_title), modifier = modifier) {
        templates.forEach { template ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(
                            onClickLabel = stringResource(R.string.template_use),
                            role = Role.Button,
                            onClick = { onPick(template) },
                        )
                        .heightIn(min = 52.dp)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(text = template.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = template.exercises.joinToString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { removedId = template.id }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.workout_remove_exercise, template.name),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    templates.find { it.id == removedId }?.let { template ->
        ConfirmDialog(
            title = stringResource(R.string.workout_remove_title, template.name),
            text = stringResource(R.string.template_remove_body),
            onConfirm = {
                removedId = null
                onRemove(template)
            },
            onDismiss = { removedId = null },
        )
    }
}

/** @param usedNames saving with one of these replaces what is there. */
@Composable
internal fun TemplateNameDialog(initial: String, usedNames: List<String>, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial.take(MAX_NAME_LENGTH)) }
    val isUsed = name.trim() in usedNames
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.template_save)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.template_field_name)) },
                supportingText = {
                    Text(stringResource(if (isUsed) R.string.template_replaces else R.string.template_save_hint))
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private const val MAX_NAME_LENGTH = 40
