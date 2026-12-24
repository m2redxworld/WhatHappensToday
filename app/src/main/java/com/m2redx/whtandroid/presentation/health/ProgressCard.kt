package com.m2redx.whtandroid.presentation.health

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.SegmentedSelector
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.time.TurkishLocale
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.domain.health.Progress
import com.m2redx.whtandroid.domain.health.ProgressExercise
import com.m2redx.whtandroid.domain.health.ProgressMeasure
import com.m2redx.whtandroid.domain.health.ProgressPoint
import com.m2redx.whtandroid.domain.health.dailyProgress
import com.m2redx.whtandroid.domain.health.progressExercises
import com.m2redx.whtandroid.domain.health.progressOf
import com.m2redx.whtandroid.domain.workout.exerciseKey
import java.text.NumberFormat
import java.time.LocalDate

/** How training went over the last weeks: day totals, or a single exercise. */
@Composable
internal fun ProgressCard(history: WorkoutHistory, modifier: Modifier = Modifier) {
    val exercises = remember(history) { history.workouts.progressExercises() }
    val totals = remember(history) { history.workouts.dailyProgress() }
    var pickedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var pickedMeasure by rememberSaveable { mutableStateOf(ProgressMeasure.SETS) }

    CardSection(title = stringResource(R.string.progress_title, history.days), modifier = modifier) {
        if (totals.isEmpty()) {
            Text(
                text = stringResource(R.string.progress_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val exercise = exercises.find { it.key == pickedKey }
            ExerciseSelector(exercises, exercise, onSelect = { pickedKey = it?.key })
            if (exercise == null) {
                val shown = totals.find { it.measure == pickedMeasure } ?: totals.first()
                if (totals.size > 1) {
                    SegmentedSelector(
                        options = totals.map { it.measure },
                        selected = shown.measure,
                        label = { stringResource(it.label) },
                        onSelect = { pickedMeasure = it },
                    )
                }
                ProgressView(shown, history, isLine = false)
            } else {
                val progress = remember(history, exercise) { history.workouts.progressOf(exercise) }
                if (progress.points.isEmpty()) {
                    Text(stringResource(R.string.progress_no_duration))
                } else {
                    ProgressView(progress, history, isLine = true)
                }
            }
        }
    }
}

/** The chart with the value of the picked day above it; the latest day until one is picked. */
@Composable
private fun ProgressView(progress: Progress, history: WorkoutHistory, isLine: Boolean) {
    val points = progress.points
    var pickedDate by remember { mutableStateOf<LocalDate?>(null) }
    val index = points.indexOfFirst { it.date == pickedDate }.takeIf { it >= 0 } ?: points.lastIndex
    val selected = points[index]
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val previousLabel = stringResource(R.string.progress_previous)
    val nextLabel = stringResource(R.string.progress_next)

    Column(
        // The chart itself cannot be read aloud, so its days are stepped through here.
        modifier = Modifier.semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
            customActions = listOfNotNull(
                points.getOrNull(index - 1)?.let { point ->
                    CustomAccessibilityAction(previousLabel) {
                        pickedDate = point.date
                        true
                    }
                },
                points.getOrNull(index + 1)?.let { point ->
                    CustomAccessibilityAction(nextLabel) {
                        pickedDate = point.date
                        true
                    }
                },
            )
        },
    ) {
        Text(
            text = stringResource(progress.measure.valueText, selected.value.toNumberText()),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = "${stringResource(progress.measure.description)} · ${selected.date.toDayText()}",
            style = MaterialTheme.typography.bodyMedium,
            color = mutedColor,
        )
    }
    ProgressChart(
        points = points,
        from = history.from,
        to = history.to,
        isLine = isLine,
        selected = selected,
        onSelect = { pickedDate = it.date },
    )
    Text(
        text = pluralStringResource(R.plurals.progress_day_count, points.size, history.days, points.size),
        style = MaterialTheme.typography.bodyMedium,
        color = mutedColor,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseSelector(
    exercises: List<ProgressExercise>,
    selected: ProgressExercise?,
    onSelect: (ProgressExercise?) -> Unit,
) {
    var isExpanded by remember { mutableStateOf(false) }
    val allLabel = stringResource(R.string.progress_all)
    ExposedDropdownMenuBox(expanded = isExpanded, onExpandedChange = { isExpanded = it }) {
        OutlinedTextField(
            value = selected?.name ?: allLabel,
            onValueChange = {},
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            readOnly = true,
            label = { Text(stringResource(R.string.progress_exercise)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
        )
        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
            modifier = Modifier.exposedDropdownSize(),
        ) {
            (listOf(null) + exercises).forEach { exercise ->
                DropdownMenuItem(
                    text = { Text(exercise?.name ?: allLabel) },
                    onClick = {
                        isExpanded = false
                        onSelect(exercise)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

private val ProgressExercise.key: String get() = "$kind ${exerciseKey(name)}"

@get:StringRes
private val ProgressMeasure.label: Int
    get() = when (this) {
        ProgressMeasure.SETS -> R.string.progress_sets
        ProgressMeasure.LIFTED_KILOGRAMS, ProgressMeasure.TOP_KILOGRAMS -> R.string.progress_weight
        ProgressMeasure.MINUTES -> R.string.progress_duration
        ProgressMeasure.TOP_REPS -> R.string.workout_field_reps
    }

@get:StringRes
private val ProgressMeasure.valueText: Int
    get() = when (this) {
        ProgressMeasure.SETS -> R.string.progress_value_sets
        ProgressMeasure.LIFTED_KILOGRAMS, ProgressMeasure.TOP_KILOGRAMS -> R.string.progress_value_kilograms
        ProgressMeasure.MINUTES -> R.string.progress_value_minutes
        ProgressMeasure.TOP_REPS -> R.string.progress_value_reps
    }

@get:StringRes
private val ProgressMeasure.description: Int
    get() = when (this) {
        ProgressMeasure.SETS -> R.string.progress_about_sets
        ProgressMeasure.LIFTED_KILOGRAMS -> R.string.progress_about_lifted
        ProgressMeasure.MINUTES -> R.string.progress_about_duration
        ProgressMeasure.TOP_KILOGRAMS -> R.string.progress_about_top_weight
        ProgressMeasure.TOP_REPS -> R.string.progress_about_top_reps
    }

/** For example "4.237,5". */
internal fun Double.toNumberText(): String =
    NumberFormat.getNumberInstance(TurkishLocale).apply { maximumFractionDigits = 1 }.format(this)

@PreviewLightDark
@Composable
private fun ProgressPreview() {
    val today = LocalDate.of(2026, 12, 24)
    val history = WorkoutHistory(today.minusDays(29), today, emptyList())
    val points = List(10) { ProgressPoint(today.minusDays(28L - it * 3), 60.0 + it * 2.5) }
    WhtTheme {
        CardSection(title = "Bench press") {
            ProgressView(Progress(ProgressMeasure.TOP_KILOGRAMS, points), history, isLine = true)
        }
    }
}
