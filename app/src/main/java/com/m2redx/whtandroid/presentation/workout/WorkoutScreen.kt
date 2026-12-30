package com.m2redx.whtandroid.presentation.workout

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.domain.model.Exercise
import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.SetValues
import com.m2redx.whtandroid.domain.model.WorkoutSet
import com.m2redx.whtandroid.domain.model.WorkoutTemplate
import com.m2redx.whtandroid.presentation.DetailHeader
import com.m2redx.whtandroid.presentation.navigation.WorkoutRoute
import java.time.LocalDate

@Composable
fun WorkoutRoute(
    route: WorkoutRoute,
    onBack: () -> Unit,
    onEditEvent: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutViewModel = hiltViewModel<WorkoutViewModel, WorkoutViewModel.Factory> { it.create(route) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val rest by viewModel.rest.collectAsStateWithLifecycle()
    var isPicking by rememberSaveable { mutableStateOf(route.isAdding) }
    // Whoever came only to add an exercise and changes their mind goes back to where they were.
    var leavesWithPicker by rememberSaveable { mutableStateOf(route.isAdding) }
    if (isPicking) {
        val closePicker = { if (leavesWithPicker) onBack() else isPicking = false }
        BackHandler(onBack = closePicker)
        ExercisePicker(
            used = uiState?.usedExercises.orEmpty(),
            onPick = { name, kind ->
                isPicking = false
                leavesWithPicker = false
                viewModel.addExercise(name, kind)
            },
            onBack = closePicker,
            // Only to start with, so that nothing is added to a workout by accident.
            templates = uiState?.takeIf { it.exercises.isEmpty() }?.templates.orEmpty(),
            onTemplatePick = {
                isPicking = false
                leavesWithPicker = false
                viewModel.addFromTemplate(it)
            },
            onTemplateRemove = viewModel::removeTemplate,
            modifier = modifier,
        )
    } else {
        WorkoutScreen(
            uiState = uiState,
            inputs = viewModel.inputs,
            actions = WorkoutActions(
                onAddExerciseClick = { isPicking = true },
                onExerciseRemove = viewModel::removeExercise,
                onSetCountChange = viewModel::setSetCount,
                onInputChange = viewModel::onInputChange,
                onCopyFirstSet = viewModel::copyFirstSetToEmptyOnes,
                onFillLikeLastTime = viewModel::fillLikeLastTime,
                onTemplatePick = viewModel::addFromTemplate,
                onTemplateRemove = viewModel::removeTemplate,
                onTemplateSave = viewModel::saveTemplate,
                onSetAdd = viewModel::addSet,
                onSetChange = viewModel::updateSet,
                onSetRemove = viewModel::removeSet,
                onFailureShown = viewModel::onFailureShown,
                onBack = onBack,
                onSaveClick = { viewModel.finish(onBack) },
                onEditEvent = onEditEvent,
            ),
            rest = rest,
            restActions = RestActions(
                onStart = viewModel::startRest,
                onExtend = viewModel::extendRest,
                onStop = viewModel::stopRest,
                onSecondsChange = viewModel::setRestSeconds,
            ),
            modifier = modifier,
        )
    }
}

class WorkoutActions(
    val onAddExerciseClick: () -> Unit = {},
    val onExerciseRemove: (Exercise) -> Unit = {},
    val onSetCountChange: (Exercise, Int) -> Unit = { _, _ -> },
    val onInputChange: (setId: Long, SetInput) -> Unit = { _, _ -> },
    val onCopyFirstSet: (Exercise) -> Unit = {},
    val onFillLikeLastTime: (Exercise) -> Unit = {},
    val onTemplatePick: (WorkoutTemplate) -> Unit = {},
    val onTemplateRemove: (WorkoutTemplate) -> Unit = {},
    val onTemplateSave: (String) -> Unit = {},
    val onSetAdd: (Exercise, SetValues) -> Unit = { _, _ -> },
    val onSetChange: (setId: Long, SetValues) -> Unit = { _, _ -> },
    val onSetRemove: (setId: Long) -> Unit = {},
    val onFailureShown: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onSaveClick: () -> Unit = {},
    val onEditEvent: () -> Unit = {},
)

/**
 * @param uiState null while loading.
 * @param inputs what is typed into the sets of strength exercises, by set id.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutScreen(
    uiState: WorkoutUiState?,
    inputs: Map<Long, SetInput>,
    actions: WorkoutActions,
    modifier: Modifier = Modifier,
    rest: RestUiState? = null,
    restActions: RestActions = RestActions(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val failedMessage = stringResource(R.string.timeline_update_failed)
    LaunchedEffect(uiState?.hasFailed) {
        if (uiState?.hasFailed == true) {
            snackbarHostState.showSnackbar(failedMessage)
            actions.onFailureShown()
        }
    }
    val exercises = uiState?.exercises.orEmpty()
    // The exercise whose duration is being written, and the entry itself unless it is a new one.
    var openExerciseId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openSetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var removedExerciseId by rememberSaveable { mutableStateOf<Long?>(null) }
    var isNamingTemplate by rememberSaveable { mutableStateOf(false) }
    // In landscape the keyboard leaves room for little more than one set.
    val isHeaderFixed = LocalWindowInfo.current.containerDpSize.height >= FixedHeaderMinHeight
    val header = @Composable {
        val count = exercises.size.takeIf { it > 0 }
            ?.let { pluralStringResource(R.plurals.workout_exercise_count, it, it) }
        DetailHeader(
            title = uiState?.title.orEmpty(),
            details = listOfNotNull(uiState?.date?.toDayText(), count),
            onBack = actions.onBack,
            onEdit = actions.onEditEvent,
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
        topBar = { if (isHeaderFixed) header() },
        bottomBar = {
            if (uiState != null && (isHeaderFixed || !WindowInsets.isImeVisible)) {
                BottomBar(
                    hasExercises = exercises.isNotEmpty(),
                    // What is not a number is not stored, and would be lost without a word.
                    canSave = exercises.flatMap { it.sets }.mapNotNull { inputs[it.id] }
                        .all { it.toValues(ExerciseKind.STRENGTH) != null },
                    onAddClick = actions.onAddExerciseClick,
                    onSaveClick = actions.onSaveClick,
                    rest = rest?.takeIf { exercises.any { it.kind == ExerciseKind.STRENGTH } && !WindowInsets.isImeVisible },
                    restActions = restActions,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!isHeaderFixed) item(key = "header") { header() }
            if (uiState != null && exercises.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(R.string.workout_empty),
                        modifier = contentWidth.padding(vertical = 16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (uiState != null && exercises.isEmpty() && uiState.templates.isNotEmpty()) {
                item(key = "templates") {
                    TemplatesCard(uiState.templates, actions.onTemplatePick, actions.onTemplateRemove, contentWidth)
                }
            }
            items(exercises, key = { it.id }) { exercise ->
                ExerciseCard(
                    exercise = exercise,
                    inputs = inputs,
                    actions = actions,
                    onSetClick = { set ->
                        openSetId = set.id
                        openExerciseId = exercise.id
                    },
                    onAddSetClick = {
                        openSetId = null
                        openExerciseId = exercise.id
                    },
                    onRemoveClick = {
                        // Nothing is lost while the sets are empty, so there is nothing to confirm.
                        if (exercise.sets.all { it.isEmpty }) {
                            actions.onExerciseRemove(exercise)
                        } else {
                            removedExerciseId = exercise.id
                        }
                    },
                    modifier = contentWidth.animateItem(),
                )
            }
            if (exercises.isNotEmpty()) {
                item(key = "save-template") {
                    TextButton(onClick = { isNamingTemplate = true }, modifier = Modifier.animateItem()) {
                        Text(stringResource(R.string.template_save))
                    }
                }
            }
        }
    }

    if (isNamingTemplate) {
        TemplateNameDialog(
            initial = uiState?.title.orEmpty(),
            usedNames = uiState?.templates.orEmpty().map { it.name },
            onSave = {
                isNamingTemplate = false
                actions.onTemplateSave(it)
            },
            onDismiss = { isNamingTemplate = false },
        )
    }
    exercises.find { it.id == openExerciseId }?.let { exercise ->
        val set = exercise.sets.find { it.id == openSetId }
        val close = { openExerciseId = null }
        DurationDialog(
            exercise = exercise,
            initial = set?.values ?: exercise.suggestNextSet(),
            onSave = { values ->
                close()
                if (set != null) actions.onSetChange(set.id, values) else actions.onSetAdd(exercise, values)
            },
            onRemove = set?.let {
                {
                    close()
                    actions.onSetRemove(it.id)
                }
            },
            onDismiss = close,
        )
    }
    exercises.find { it.id == removedExerciseId }?.let { exercise ->
        ConfirmDialog(
            title = stringResource(R.string.workout_remove_title, exercise.name),
            text = stringResource(R.string.workout_remove_body),
            onConfirm = {
                removedExerciseId = null
                actions.onExerciseRemove(exercise)
            },
            onDismiss = { removedExerciseId = null },
        )
    }
}

/** The same entry of the last workout or, when that one was shorter, what was just done. */
internal fun Exercise.suggestNextSet(): SetValues? = previousSets.getOrNull(sets.size) ?: sets.lastOrNull()?.values

/** Everything is stored as it is entered, but people look for a button that says so and brings them back. */
@Composable
private fun BottomBar(
    hasExercises: Boolean,
    canSave: Boolean,
    onAddClick: () -> Unit,
    onSaveClick: () -> Unit,
    rest: RestUiState?,
    restActions: RestActions,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (rest != null) {
            RestBar(
                rest = rest,
                actions = restActions,
                modifier = Modifier
                    .widthIn(max = MaxContentWidth)
                    .padding(start = 20.dp, top = 8.dp, end = 20.dp),
            )
        }
        Row(
            modifier = Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasExercises) {
                FilledTonalButton(
                    onClick = onAddClick,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 56.dp),
                    contentPadding = BarButtonPadding,
                ) { AddExerciseLabel() }
                Button(
                    onClick = onSaveClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp),
                    enabled = canSave,
                    contentPadding = BarButtonPadding,
                ) { Text(text = stringResource(R.string.action_save), style = MaterialTheme.typography.titleMedium) }
            } else {
                Button(
                    onClick = onAddClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp),
                ) { AddExerciseLabel() }
            }
        }
    }
}

@Composable
private fun AddExerciseLabel() {
    Icon(painter = painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(20.dp))
    Text(
        text = stringResource(R.string.workout_add_exercise),
        modifier = Modifier.padding(start = 6.dp),
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun ExerciseCard(
    exercise: Exercise,
    inputs: Map<Long, SetInput>,
    actions: WorkoutActions,
    onSetClick: (WorkoutSet) -> Unit,
    onAddSetClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(start = 18.dp, top = 8.dp, end = 8.dp, bottom = 8.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExerciseImage(figure = figureOf(exercise.name, exercise.kind), size = 64.dp)
                Text(
                    text = exercise.name,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                )
                IconButton(onClick = onRemoveClick) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.workout_remove_exercise, exercise.name),
                        tint = mutedColor,
                    )
                }
            }
            if (exercise.previousSets.isNotEmpty()) {
                Text(
                    text = stringResource(
                        R.string.workout_last_time,
                        exercise.previousSets.map { setText(it) }.joinToString(),
                    ),
                    modifier = Modifier.padding(end = 10.dp, bottom = 6.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = mutedColor,
                )
            }
            when (exercise.kind) {
                ExerciseKind.STRENGTH -> StrengthSets(
                    exercise = exercise,
                    inputs = inputs,
                    actions = actions,
                    modifier = Modifier.padding(top = 4.dp, end = 10.dp, bottom = 10.dp),
                )
                ExerciseKind.ENDURANCE -> {
                    exercise.sets.forEachIndexed { index, set ->
                        DurationRow(
                            number = (index + 1).takeIf { exercise.sets.size > 1 },
                            values = set.values,
                            onClick = { onSetClick(set) },
                        )
                    }
                    TextButton(onClick = onAddSetClick, modifier = Modifier.align(Alignment.End)) {
                        Text(stringResource(R.string.workout_add_part))
                    }
                }
            }
        }
    }
}

/** The number of sets and, below it, a place to fill in each of them. */
@Composable
private fun StrengthSets(
    exercise: Exercise,
    inputs: Map<Long, SetInput>,
    actions: WorkoutActions,
    modifier: Modifier = Modifier,
) {
    // A smaller number of sets that would remove some already filled in.
    var pendingCount by rememberSaveable { mutableStateOf<Int?>(null) }
    val sets = exercise.sets
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SetCountSelector(
            count = sets.size,
            onSelect = { count ->
                if (sets.drop(count).all { it.isEmpty }) {
                    actions.onSetCountChange(exercise, count)
                } else {
                    pendingCount = count
                }
            },
        )
        sets.forEachIndexed { index, set ->
            key(set.id) {
                SetRow(
                    number = index + 1,
                    input = inputs[set.id] ?: set.values.toInput(),
                    isLast = index == sets.lastIndex,
                    onChange = { actions.onInputChange(set.id, it) },
                )
            }
        }
        if (exercise.previousSets.isNotEmpty() && sets.all { it.isEmpty }) {
            TextButton(onClick = { actions.onFillLikeLastTime(exercise) }, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.workout_fill_last_time))
            }
        }
        if (sets.size > 1 && sets.first().isDone && sets.any { it.isEmpty }) {
            TextButton(onClick = { actions.onCopyFirstSet(exercise) }, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.workout_copy_first_set))
            }
        }
    }
    pendingCount?.let { count ->
        ConfirmDialog(
            title = stringResource(R.string.workout_fewer_sets_title, count),
            text = stringResource(R.string.workout_fewer_sets_body),
            onConfirm = {
                pendingCount = null
                actions.onSetCountChange(exercise, count)
            },
            onDismiss = { pendingCount = null },
        )
    }
}

private val WorkoutSet.isDone: Boolean get() = (values as? SetValues.Strength)?.reps != null

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetCountSelector(count: Int, onSelect: (Int) -> Unit) {
    var isExpanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = isExpanded, onExpandedChange = { isExpanded = it }) {
        OutlinedTextField(
            value = if (count > 0) stringResource(R.string.workout_set_count, count) else "",
            onValueChange = {},
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            readOnly = true,
            label = { Text(stringResource(R.string.workout_field_set_count)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
        )
        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
            modifier = Modifier.exposedDropdownSize(),
        ) {
            for (option in 1..maxOf(MAX_SETS, count)) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.workout_set_count, option)) },
                    onClick = {
                        isExpanded = false
                        if (option != count) onSelect(option)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
private fun SetRow(number: Int, input: SetInput, isLast: Boolean, onChange: (SetInput) -> Unit) {
    val title = stringResource(R.string.workout_set_number, number)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.widthIn(min = 48.dp),
            style = MaterialTheme.typography.titleSmall,
        )
        // Tells the fields of different sets apart when they are read aloud.
        val fieldModifier = Modifier
            .weight(1f)
            .semantics { contentDescription = title }
        NumberField(
            value = input.reps,
            label = R.string.workout_field_reps,
            modifier = fieldModifier,
            isError = input.copy(kilograms = "").toValues(ExerciseKind.STRENGTH) == null,
        ) { onChange(input.copy(reps = it)) }
        NumberField(
            value = input.kilograms,
            label = R.string.workout_field_weight,
            modifier = fieldModifier,
            isDecimal = true,
            isLast = isLast,
            isError = input.copy(reps = "").toValues(ExerciseKind.STRENGTH) == null,
        ) { onChange(input.copy(kilograms = it)) }
    }
}

/** @param number null when there is only one. */
@Composable
private fun DurationRow(number: Int?, values: SetValues, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = stringResource(R.string.action_edit), role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (number != null) {
            Text(
                text = stringResource(R.string.workout_part_number, number),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(text = setText(values), style = MaterialTheme.typography.titleMedium)
    }
}

/** For example "10 × 100 kg" or "30 dk · 5 km". */
@Composable
internal fun setText(values: SetValues): String = when (values) {
    is SetValues.Strength -> {
        val reps = values.reps ?: 0
        values.weightGrams?.let { stringResource(R.string.workout_reps_and_weight, reps, it.toThousandsText()) }
            ?: stringResource(R.string.workout_reps, reps)
    }
    is SetValues.Endurance ->
        listOfNotNull(values.seconds?.let { durationText(it) }, values.meters?.let { distanceText(it) })
            .joinToString(" · ")
}

@Composable
internal fun durationText(seconds: Int): String = listOfNotNull(
    (seconds / 60).takeIf { it > 0 }?.let { stringResource(R.string.workout_minutes, it) },
    (seconds % 60).takeIf { it > 0 }?.let { stringResource(R.string.workout_seconds, it) },
).joinToString(" ")

@Composable
internal fun distanceText(meters: Int): String = stringResource(R.string.workout_kilometers, meters.toThousandsText())

/** @param onRemove null for a new entry. */
@Composable
private fun DurationDialog(
    exercise: Exercise,
    initial: SetValues?,
    onSave: (SetValues) -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var input by rememberSaveable(stateSaver = SetInputSaver) { mutableStateOf(initial?.toInput() ?: SetInput()) }
    val values = input.toValues(exercise.kind)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(exercise.name) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberField(input.minutes, R.string.workout_field_minutes, Modifier.weight(1f)) {
                        input = input.copy(minutes = it)
                    }
                    NumberField(input.seconds, R.string.workout_field_seconds, Modifier.weight(1f)) {
                        input = input.copy(seconds = it)
                    }
                }
                NumberField(
                    value = input.kilometers,
                    label = R.string.workout_field_distance,
                    modifier = Modifier.fillMaxWidth(),
                    isDecimal = true,
                    isLast = true,
                ) { input = input.copy(kilometers = it) }
            }
        },
        confirmButton = {
            TextButton(onClick = { values?.let(onSave) }, enabled = values != null) {
                Text(stringResource(R.string.action_save))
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

@Composable
private fun NumberField(
    value: String,
    @StringRes label: Int,
    modifier: Modifier = Modifier,
    isDecimal: Boolean = false,
    isLast: Boolean = false,
    isError: Boolean = false,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        label = { Text(text = stringResource(label), maxLines = 1) },
        isError = isError,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number,
            imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
        ),
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
    )
}

@Composable
internal fun ConfirmDialog(title: String, text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.action_delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private val SetInputSaver = listSaver<SetInput, String>(
    save = { listOf(it.reps, it.kilograms, it.minutes, it.seconds, it.kilometers) },
    restore = { (reps, kilograms, minutes, seconds, kilometers) ->
        SetInput(reps, kilograms, minutes, seconds, kilometers)
    },
)

private const val MAX_SETS = 10
private val MaxContentWidth = 640.dp
private val BarButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
private val FixedHeaderMinHeight = 480.dp

@PreviewLightDark
@Composable
private fun WorkoutPreview() {
    val bench = SetValues.Strength(10, 100_000)
    WhtTheme {
        WorkoutScreen(
            uiState = WorkoutUiState(
                title = "Spor",
                date = LocalDate.of(2026, 12, 25),
                exercises = listOf(
                    Exercise(
                        id = 1,
                        name = "Bench press",
                        kind = ExerciseKind.STRENGTH,
                        sets = listOf(WorkoutSet(1, bench), WorkoutSet(2, SetValues.Strength(null, null))),
                        previousSets = listOf(bench, bench),
                    ),
                    Exercise(2, "Koşu", ExerciseKind.ENDURANCE, emptyList(), emptyList()),
                ),
            ),
            inputs = emptyMap(),
            actions = WorkoutActions(),
        )
    }
}
