package com.m2redx.whtandroid.presentation.eventform

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.RoundIconButton
import com.m2redx.whtandroid.core.designsystem.component.SegmentedSelector
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.time.toDayName
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toFullDateText
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.presentation.AllDayReminderOptions
import com.m2redx.whtandroid.presentation.TimedReminderOptions
import com.m2redx.whtandroid.presentation.label
import com.m2redx.whtandroid.presentation.mustAskToNotify
import com.m2redx.whtandroid.presentation.navigation.EventFormRoute
import com.m2redx.whtandroid.presentation.reminderLabel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun EventFormRoute(
    route: EventFormRoute,
    onBack: () -> Unit,
    onFinished: (created: Event?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EventFormViewModel = hiltViewModel<EventFormViewModel, EventFormViewModel.Factory> { it.create(route) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isFinished) {
        if (uiState.isFinished) onFinished(uiState.created)
    }
    val context = LocalContext.current
    // The answer only decides whether the reminder will be shown; the event is saved either way.
    val notificationRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.save()
    }
    EventFormScreen(
        uiState = uiState,
        actions = EventFormActions(
            onFormChange = viewModel::setForm,
            onTypeChange = viewModel::setType,
            onDatedChange = viewModel::setDated,
            onAllDayChange = viewModel::setAllDay,
            onSave = {
                if (uiState.form?.reminder != null && context.mustAskToNotify()) {
                    notificationRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.save()
                }
            },
            onDelete = viewModel::delete,
            onFailureShown = viewModel::onFailureShown,
            onBack = onBack,
        ),
        modifier = modifier,
    )
}

class EventFormActions(
    val onFormChange: (EventForm) -> Unit = {},
    val onTypeChange: (EventType) -> Unit = {},
    val onDatedChange: (Boolean) -> Unit = {},
    val onAllDayChange: (Boolean) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onFailureShown: () -> Unit = {},
    val onBack: () -> Unit = {},
)

@Composable
fun EventFormScreen(uiState: EventFormUiState, actions: EventFormActions, modifier: Modifier = Modifier) {
    val snackbarHostState = remember { SnackbarHostState() }
    val failedMessage = stringResource(R.string.form_failed)
    LaunchedEffect(uiState.hasFailed) {
        if (uiState.hasFailed) {
            snackbarHostState.showSnackbar(failedMessage)
            actions.onFailureShown()
        }
    }
    var isConfirmingDelete by rememberSaveable { mutableStateOf(false) }

    val header = @Composable {
        FormHeader(
            isEditing = uiState.isEditing,
            onBack = actions.onBack,
            onDelete = { isConfirmingDelete = true },
        )
    }
    val saveBar = @Composable {
        SaveBar(enabled = uiState.form?.canSave == true && !uiState.isBusy, onSave = actions.onSave)
    }
    // In landscape the keyboard leaves room for a single field, so nothing else may stay in place.
    val areBarsFixed = LocalWindowInfo.current.containerDpSize.height >= FixedBarsMinHeight

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
        topBar = { if (areBarsFixed) header() },
        bottomBar = { if (areBarsFixed) saveBar() },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        val form = uiState.form ?: return@Scaffold
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = MaxContentWidth)
                    .fillMaxWidth(),
            ) {
                if (!areBarsFixed) header()
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    TextFields(form = form, onFormChange = actions.onFormChange)
                    CardSection(title = stringResource(R.string.form_section_type)) {
                        ChipGroup {
                            EventType.entries.forEach { type ->
                                Chip(stringResource(type.label), type == form.type) { actions.onTypeChange(type) }
                            }
                        }
                    }
                    CardSection(title = stringResource(R.string.form_section_category)) {
                        ChipGroup {
                            EventCategory.entries.forEach { category ->
                                Chip(stringResource(category.label), category == form.category) {
                                    actions.onFormChange(form.copy(category = category))
                                }
                            }
                        }
                        val hint = when (form.category) {
                            EventCategory.GENERAL -> null
                            EventCategory.SHOPPING -> R.string.form_shopping_hint
                            EventCategory.WORKOUT -> R.string.form_workout_hint
                        }
                        if (hint != null && !uiState.isEditing) {
                            Text(
                                text = stringResource(hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    CardSection(title = stringResource(R.string.form_section_time)) {
                        TimeFields(form = form, actions = actions)
                    }
                    if (form.date != null) {
                        CardSection(title = stringResource(R.string.event_type_reminder)) {
                            ReminderFields(form = form, onFormChange = actions.onFormChange)
                        }
                        CardSection(title = stringResource(R.string.form_section_repeat)) {
                            RepeatFields(form = form, onFormChange = actions.onFormChange)
                        }
                    }
                }
                if (!areBarsFixed) saveBar()
            }
        }
    }

    if (isConfirmingDelete) {
        DeleteDialog(
            isRepeating = uiState.form?.repeat != Repeat.NONE,
            onConfirm = {
                isConfirmingDelete = false
                actions.onDelete()
            },
            onDismiss = { isConfirmingDelete = false },
        )
    }
}

@Composable
private fun FormHeader(isEditing: Boolean, onBack: () -> Unit, onDelete: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundIconButton(R.drawable.ic_back, stringResource(R.string.action_back), onBack)
            Text(
                text = stringResource(if (isEditing) R.string.form_title_edit else R.string.form_title_new),
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
            )
            if (isEditing) RoundIconButton(R.drawable.ic_delete, stringResource(R.string.action_delete), onDelete)
        }
    }
}

@Composable
private fun SaveBar(enabled: Boolean, onSave: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
        contentAlignment = Alignment.Center,
    ) {
        Button(
            onClick = onSave,
            modifier = Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .heightIn(min = 56.dp),
            enabled = enabled,
        ) {
            Text(text = stringResource(R.string.action_save), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun TextFields(form: EventForm, onFormChange: (EventForm) -> Unit) {
    val keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = form.title,
            onValueChange = { onFormChange(form.copy(title = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.form_field_title)) },
            keyboardOptions = keyboardOptions,
            shape = MaterialTheme.shapes.medium,
        )
        OutlinedTextField(
            value = form.description,
            onValueChange = { onFormChange(form.copy(description = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.form_field_description)) },
            keyboardOptions = keyboardOptions,
            shape = MaterialTheme.shapes.medium,
        )
    }
}

private enum class Picker { DATE, START, END }

@Composable
private fun ColumnScope.TimeFields(form: EventForm, actions: EventFormActions) {
    var openPicker by rememberSaveable { mutableStateOf<Picker?>(null) }

    if (form.type == EventType.TASK) {
        SwitchRow(stringResource(R.string.form_undated), form.date == null) { actions.onDatedChange(!it) }
    }
    val date = form.date ?: return
    ValueRow(stringResource(R.string.form_date), date.toFullDateText()) { openPicker = Picker.DATE }
    SwitchRow(stringResource(R.string.event_all_day), form.startTime == null, actions.onAllDayChange)
    if (form.startTime != null) {
        ValueRow(stringResource(R.string.form_start), form.startTime.toTimeText()) { openPicker = Picker.START }
        ValueRow(stringResource(R.string.form_end), endText(form)) { openPicker = Picker.END }
        if (form.endTime != null) {
            TextButton(
                onClick = { actions.onFormChange(form.copy(endTime = null)) },
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(stringResource(R.string.form_end_remove))
            }
        }
    }
    if (form.zone != ZoneId.systemDefault()) {
        Text(
            text = stringResource(R.string.form_zone_note, form.zone.id),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    val close = { openPicker = null }
    when (openPicker) {
        null -> Unit
        Picker.DATE -> EventDatePicker(date, onPick = { actions.onFormChange(form.withDate(it)) }, onDismiss = close)
        Picker.START -> EventTimePicker(
            title = stringResource(R.string.form_start),
            initial = form.startTime ?: LocalTime.NOON,
            onPick = { actions.onFormChange(form.withStartTime(it)) },
            onDismiss = close,
        )
        Picker.END -> EventTimePicker(
            title = stringResource(R.string.form_end),
            initial = form.endTime ?: (form.startTime ?: LocalTime.NOON).plusHours(1),
            onPick = { actions.onFormChange(form.copy(endTime = it)) },
            onDismiss = close,
        )
    }
}

@Composable
private fun endText(form: EventForm): String {
    val time = form.endTime?.toTimeText() ?: return stringResource(R.string.form_end_none)
    return if (form.endsNextDay) stringResource(R.string.form_end_next_day, time) else time
}

@Composable
private fun ReminderFields(form: EventForm, onFormChange: (EventForm) -> Unit) {
    val isAllDay = form.startTime == null
    val options = (if (isAllDay) AllDayReminderOptions else TimedReminderOptions)
        .filter { it != null || form.type != EventType.REMINDER }
    ChipGroup {
        options.forEach { minutes ->
            Chip(reminderLabel(minutes, isAllDay), minutes == form.reminder) {
                onFormChange(form.copy(reminderChoice = ReminderChoice(minutes)))
            }
        }
    }
    form.reminderAt?.let { at ->
        val isPast = form.repeat == Repeat.NONE && remember(form) { at <= ZonedDateTime.now() }
        Text(
            text = if (isPast) {
                stringResource(R.string.form_reminder_past)
            } else {
                stringResource(R.string.form_reminder_at, at.toLocalDate().toDayText(), at.toLocalTime().toTimeText())
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SwitchRow(stringResource(R.string.reminder_ring), form.rings) { onFormChange(form.copy(ringsChoice = it)) }
    }
}

@Composable
private fun RepeatFields(form: EventForm, onFormChange: (EventForm) -> Unit) {
    SegmentedSelector(
        options = Repeat.entries,
        selected = form.repeat,
        label = { stringResource(it.label) },
        onSelect = { onFormChange(form.withRepeat(it)) },
    )
    if (form.repeat == Repeat.WEEKLY) {
        ChipGroup {
            DayOfWeek.entries.forEach { day ->
                Chip(day.toDayName(), day in form.weekDays) { onFormChange(form.withWeekDayToggled(day)) }
            }
        }
    }
}

@Composable
private fun ChipGroup(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun Chip(label: String, isSelected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = isSelected, onClick = onClick, label = { Text(label) })
}

@Composable
private fun SwitchRow(label: String, isChecked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isChecked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = isChecked, onCheckedChange = null)
    }
}

@Composable
private fun ValueRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun DeleteDialog(isRepeating: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.form_delete_title)) },
        text = {
            Text(stringResource(if (isRepeating) R.string.form_delete_body_repeating else R.string.form_delete_body))
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.action_delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@get:StringRes
private val Repeat.label: Int
    get() = when (this) {
        Repeat.NONE -> R.string.form_repeat_none
        Repeat.DAILY -> R.string.form_repeat_daily
        Repeat.WEEKLY -> R.string.form_repeat_weekly
    }

private val MaxContentWidth = 640.dp
private val FixedBarsMinHeight = 480.dp

@PreviewLightDark
@Composable
private fun EventFormPreview() {
    WhtTheme {
        EventFormScreen(
            uiState = EventFormUiState(
                form = EventForm(
                    title = "Dişçi randevusu",
                    type = EventType.EVENT,
                    date = LocalDate.of(2026, 12, 23),
                    startTime = LocalTime.of(10, 0),
                    zone = ZoneId.systemDefault(),
                ),
            ),
            actions = EventFormActions(),
        )
    }
}
