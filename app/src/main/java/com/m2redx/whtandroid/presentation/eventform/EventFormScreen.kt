package com.m2redx.whtandroid.presentation.eventform

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.RoundIconButton
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.component.singleChoice
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.time.toDayName
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toFullDateText
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.presentation.AllDayReminderOptions
import com.m2redx.whtandroid.presentation.TimedReminderOptions
import com.m2redx.whtandroid.presentation.label
import com.m2redx.whtandroid.presentation.mustAskToNotify
import com.m2redx.whtandroid.presentation.navigation.EventFormRoute
import com.m2redx.whtandroid.presentation.pet.recurrenceText
import com.m2redx.whtandroid.presentation.reminderLabel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun EventFormRoute(
    route: EventFormRoute,
    onBack: () -> Unit,
    onFinished: (EventFormOutcome) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EventFormViewModel = hiltViewModel<EventFormViewModel, EventFormViewModel.Factory> { it.create(route) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.outcome) { uiState.outcome?.let(onFinished) }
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
    var isConfirmingLeave by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = uiState.hasChanges) { isConfirmingLeave = true }

    val header = @Composable {
        FormHeader(
            isEditing = uiState.isEditing,
            onBack = { if (uiState.hasChanges) isConfirmingLeave = true else actions.onBack() },
            // Can be taken back, so only what reaches further than this one day is worth a question.
            onDelete = {
                if (uiState.initialForm?.repeat == Repeat.NONE) actions.onDelete() else isConfirmingDelete = true
            },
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
                    OutlinedTextField(
                        value = form.title,
                        onValueChange = { actions.onFormChange(form.copy(title = it)) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.form_field_title)) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        shape = MaterialTheme.shapes.medium,
                    )
                    FormSections(
                        form = form,
                        isEditing = uiState.isEditing,
                        isTimeSuggested = uiState.isTimeSuggested,
                        actions = actions,
                    )
                }
                if (!areBarsFixed) saveBar()
            }
        }
    }

    if (isConfirmingDelete) {
        ConfirmDialog(
            title = stringResource(R.string.form_delete_title),
            text = stringResource(R.string.form_delete_body_repeating),
            confirm = stringResource(R.string.action_delete),
            dismiss = stringResource(R.string.action_cancel),
            onConfirm = {
                isConfirmingDelete = false
                actions.onDelete()
            },
            onDismiss = { isConfirmingDelete = false },
        )
    }
    if (isConfirmingLeave) {
        ConfirmDialog(
            title = stringResource(R.string.form_leave_title),
            text = stringResource(R.string.form_leave_body),
            confirm = stringResource(R.string.form_leave_confirm),
            dismiss = stringResource(R.string.form_leave_stay),
            onConfirm = {
                isConfirmingLeave = false
                actions.onBack()
            },
            onDismiss = { isConfirmingLeave = false },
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

private enum class FormSection { TIME, REMINDER, REPEAT, TYPE, CATEGORY, NOTE }

/** Everything but the title: what was chosen can be seen at a glance, and one part at a time is open to change it. */
@Composable
private fun FormSections(form: EventForm, isEditing: Boolean, isTimeSuggested: Boolean, actions: EventFormActions) {
    var openSection by rememberSaveable { mutableStateOf(if (isTimeSuggested) FormSection.TIME else null) }

    @Composable
    fun Section(section: FormSection, label: String, value: String, content: @Composable ColumnScope.() -> Unit) =
        ExpandableRow(
            isExpanded = openSection == section,
            onToggle = { openSection = if (openSection == section) null else section },
            header = { SectionSummary(label, value) },
            content = content,
        )

    FormCard {
        ExpandableRow(
            isExpanded = openSection == FormSection.TIME,
            onToggle = { openSection = if (openSection == FormSection.TIME) null else FormSection.TIME },
            header = { ScheduleSummary(form) },
        ) {
            TimeFields(form = form, actions = actions)
        }
    }
    FormCard {
        if (form.date != null) {
            Section(FormSection.REMINDER, stringResource(R.string.event_type_reminder), reminderSummary(form)) {
                ReminderFields(form = form, onFormChange = actions.onFormChange)
            }
            val repeat = form.recurrence?.let { recurrenceText(it) } ?: stringResource(R.string.form_repeat_none)
            Section(FormSection.REPEAT, stringResource(R.string.form_section_repeat), repeat) {
                RepeatFields(form = form, onFormChange = actions.onFormChange)
            }
        }
        Section(FormSection.TYPE, stringResource(R.string.form_section_type), stringResource(form.type.label)) {
            ChipGroup {
                EventType.entries.forEach { type ->
                    Chip(stringResource(type.label), type == form.type) { actions.onTypeChange(type) }
                }
            }
            Text(
                text = stringResource(form.type.explanation),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Section(FormSection.CATEGORY, stringResource(R.string.form_section_category), stringResource(form.category.contentLabel)) {
            CategoryFields(form = form, isEditing = isEditing, onFormChange = actions.onFormChange)
        }
        val note = form.description.trim().ifEmpty { stringResource(R.string.form_end_none) }
        Section(FormSection.NOTE, stringResource(R.string.form_field_note), note) {
            OutlinedTextField(
                value = form.description,
                onValueChange = { actions.onFormChange(form.copy(description = it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.form_field_description)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.medium,
            )
        }
    }
}

@Composable
private fun FormCard(content: @Composable ColumnScope.() -> Unit) = Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainer,
) {
    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp), content = content)
}

@Composable
private fun ExpandableRow(
    isExpanded: Boolean,
    onToggle: () -> Unit,
    header: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val rotation by animateFloatAsState(if (isExpanded) -90f else 90f, label = "arrow")
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics {
                    if (isExpanded) collapse { onToggle(); true } else expand { onToggle(); true }
                }
                .heightIn(min = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            header()
            Icon(
                painter = painterResource(R.drawable.ic_next),
                contentDescription = null,
                modifier = Modifier.rotate(rotation),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content,
            )
        }
    }
}

/** Large, because a time that was misheard has to stand out. */
@Composable
private fun RowScope.ScheduleSummary(form: EventForm) = Column(
    modifier = Modifier
        .weight(1f)
        .padding(vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
) {
    Text(text = scheduleText(form), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    form.firstDate?.toFullDateText()?.let { date ->
        Text(
            text = if (form.repeat == Repeat.NONE) date else stringResource(R.string.form_first_day, date),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RowScope.SectionSummary(label: String, value: String) {
    Text(text = label, style = MaterialTheme.typography.bodyLarge)
    Text(
        text = value,
        modifier = Modifier.weight(1f),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.End,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun reminderSummary(form: EventForm): String {
    val label = reminderLabel(form.reminder, isAllDay = form.startTime == null)
    return if (isReminderMissed(form)) stringResource(R.string.form_reminder_missed, label) else label
}

@Composable
private fun isReminderMissed(form: EventForm): Boolean = remember(form) {
    form.repeat == Repeat.NONE && form.reminderAt?.let { it <= ZonedDateTime.now() } == true
}

@Composable
private fun CategoryFields(form: EventForm, isEditing: Boolean, onFormChange: (EventForm) -> Unit) {
    ChipGroup {
        EventCategory.entries.forEach { category ->
            Chip(stringResource(category.contentLabel), category == form.category) { onFormChange(form.copy(category = category)) }
        }
    }
    val hint = when (form.category) {
        EventCategory.GENERAL -> null
        EventCategory.SHOPPING -> R.string.form_shopping_hint
        EventCategory.WORKOUT -> R.string.form_workout_hint
    }
    if (hint != null && !isEditing) {
        Text(
            text = stringResource(hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    SwitchRow(stringResource(R.string.event_all_day), form.startTime == null, actions.onAllDayChange)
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
        Text(
            text = if (isReminderMissed(form)) {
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
    ChipGroup {
        Repeat.entries.forEach { repeat ->
            Chip(stringResource(repeat.label), repeat == form.repeat) {
                if (repeat != form.repeat) onFormChange(form.withRepeat(repeat))
            }
        }
    }
    if (form.repeat == Repeat.WEEKLY) {
        ChipGroup {
            DayOfWeek.entries.forEach { day ->
                Chip(day.toDayName(), day in form.weekDays, isOnlyChoice = false) { onFormChange(form.withWeekDayToggled(day)) }
            }
        }
    }
    val hint = when {
        form.repeat == Repeat.YEARLY && form.dayOfMonth == 29 && form.date?.month == Month.FEBRUARY ->
            stringResource(R.string.form_repeat_leap_day)
        form.repeat == Repeat.YEARLY -> stringResource(R.string.form_repeat_follows_date)
        form.repeat == Repeat.MONTHLY && (form.dayOfMonth ?: 0) > 28 -> stringResource(R.string.form_repeat_short_months)
        form.repeat == Repeat.MONTHLY -> stringResource(R.string.form_repeat_follows_date)
        else -> null
    }
    if (hint != null) {
        Text(
            text = hint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChipGroup(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun Chip(label: String, isSelected: Boolean, isOnlyChoice: Boolean = true, onClick: () -> Unit) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { Text(label) },
        modifier = if (isOnlyChoice) Modifier.singleChoice() else Modifier,
    )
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
internal fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    dismiss: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = { Text(text) },
    confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(dismiss) } },
)

@get:StringRes
private val EventType.explanation: Int
    get() = when (this) {
        EventType.EVENT -> R.string.form_type_about_event
        EventType.TASK -> R.string.form_type_about_task
        EventType.ROUTINE -> R.string.form_type_about_routine
        EventType.REMINDER -> R.string.form_type_about_reminder
    }

/** What opens along with the plan. */
@get:StringRes
private val EventCategory.contentLabel: Int
    get() = when (this) {
        EventCategory.GENERAL -> R.string.form_content_none
        EventCategory.SHOPPING -> R.string.form_content_shopping
        EventCategory.WORKOUT -> R.string.form_content_workout
    }

@get:StringRes
private val Repeat.label: Int
    get() = when (this) {
        Repeat.NONE -> R.string.form_repeat_none
        Repeat.DAILY -> R.string.form_repeat_daily
        Repeat.WEEKLY -> R.string.form_repeat_weekly
        Repeat.MONTHLY -> R.string.form_repeat_monthly
        Repeat.YEARLY -> R.string.form_repeat_yearly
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
