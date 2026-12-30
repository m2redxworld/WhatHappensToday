package com.m2redx.whtandroid.presentation.workout

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.Placeholder
import com.m2redx.whtandroid.core.designsystem.component.SegmentedSelector
import com.m2redx.whtandroid.core.designsystem.component.fieldName
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.WorkoutTemplate
import com.m2redx.whtandroid.domain.workout.ExerciseCatalog
import com.m2redx.whtandroid.domain.workout.exerciseKey
import com.m2redx.whtandroid.presentation.DetailHeader

/**
 * @param used exercises logged before, most recent first.
 * @param templates whole workouts to add at once.
 */
@Composable
internal fun ExercisePicker(
    used: Map<ExerciseKind, List<String>>,
    onPick: (String, ExerciseKind) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    templates: List<WorkoutTemplate> = emptyList(),
    onTemplatePick: (WorkoutTemplate) -> Unit = {},
    onTemplateRemove: (WorkoutTemplate) -> Unit = {},
) {
    var kind by rememberSaveable { mutableStateOf(ExerciseKind.STRENGTH) }
    var query by rememberSaveable { mutableStateOf("") }
    val usedNames = used[kind].orEmpty()
    val groups = remember(kind, query, usedNames) { ExerciseCatalog.search(kind, query, usedNames) }
    val isNew = query.isNotBlank() && groups.none { group ->
        group.names.any { exerciseKey(it) == exerciseKey(query) }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
        topBar = { DetailHeader(stringResource(R.string.workout_add_exercise), details = emptyList(), onBack = onBack) },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        val contentWidth = Modifier
            .widthIn(max = MaxContentWidth)
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Scrolls away with the list, because in landscape the keyboard leaves little room.
            item(key = "search") {
                Column(modifier = contentWidth, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SegmentedSelector(
                        options = ExerciseKind.entries,
                        selected = kind,
                        label = { stringResource(it.label) },
                        onSelect = { kind = it },
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .fieldName(stringResource(R.string.workout_search_hint)),
                        placeholder = { Placeholder(stringResource(R.string.workout_search_hint)) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            }
            if (templates.isNotEmpty() && query.isBlank()) {
                item(key = "templates") {
                    TemplatesCard(templates, onTemplatePick, onTemplateRemove, contentWidth.padding(top = 18.dp))
                }
            }
            if (isNew) {
                item(key = "new") {
                    val name = query.trim()
                    PickerRow(
                        text = stringResource(R.string.workout_add_own, name),
                        figure = figureOf(name, kind),
                        onClick = { onPick(name, kind) },
                        modifier = contentWidth,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            groups.forEach { group ->
                item(key = "title-${group.title}") {
                    Text(
                        text = group.title ?: stringResource(R.string.workout_used_before),
                        modifier = contentWidth
                            .padding(top = 18.dp, bottom = 4.dp)
                            .semantics { heading() },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(group.names, key = { "exercise-$it" }) { name ->
                    PickerRow(
                        text = name,
                        figure = figureOf(name, kind),
                        onClick = { onPick(name, kind) },
                        modifier = contentWidth,
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerRow(
    text: String,
    figure: ExerciseFigure,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
) {
    Row(
        modifier = modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExerciseImage(figure = figure, size = 56.dp)
        Text(text = text, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

@get:StringRes
private val ExerciseKind.label: Int
    get() = when (this) {
        ExerciseKind.STRENGTH -> R.string.workout_kind_strength
        ExerciseKind.ENDURANCE -> R.string.workout_kind_endurance
    }

private val MaxContentWidth = 640.dp

@PreviewLightDark
@Composable
private fun ExercisePickerPreview() {
    WhtTheme {
        ExercisePicker(
            used = mapOf(ExerciseKind.STRENGTH to listOf("Bench press")),
            onPick = { _, _ -> },
            onBack = {},
        )
    }
}
