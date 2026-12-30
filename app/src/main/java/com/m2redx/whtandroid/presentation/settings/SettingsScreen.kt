package com.m2redx.whtandroid.presentation.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.RoundIconButton
import com.m2redx.whtandroid.core.designsystem.component.SegmentedSelector
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.CalendarSettings
import com.m2redx.whtandroid.domain.model.ReminderSettings
import com.m2redx.whtandroid.domain.model.ThemePreference
import com.m2redx.whtandroid.presentation.TimedReminderOptions
import com.m2redx.whtandroid.presentation.eventform.EventTimePicker
import com.m2redx.whtandroid.presentation.mustAskToNotify
import com.m2redx.whtandroid.presentation.openAppSettings
import com.m2redx.whtandroid.presentation.reminderLabel
import java.time.LocalTime

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onIntroClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    var canNotify by remember { mutableStateOf(true) }
    val notificationRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        canNotify = context.canNotify()
    }
    val alarmRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        canNotify = context.canNotify()
        viewModel.tryAlarm()
    }
    var isAlarmMuted by remember { mutableStateOf(false) }
    var calendarAccess by rememberSaveable { mutableStateOf(CalendarAccess.NOT_GRANTED) }
    val calendarRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        calendarAccess = if (granted) CalendarAccess.GRANTED else CalendarAccess.REFUSED
        if (granted) {
            viewModel.loadCalendars()
            // Only now, so that the plan is read again with access.
            uiState.calendar?.let { viewModel.setCalendar(it.copy(isEnabled = true)) }
        }
    }
    // Checked every time, because the user can change it in the system's settings meanwhile.
    LifecycleResumeEffect(Unit) {
        canNotify = context.canNotify()
        isAlarmMuted = context.isAlarmMuted()
        if (context.canReadCalendar()) {
            calendarAccess = CalendarAccess.GRANTED
            viewModel.loadCalendars()
        } else if (calendarAccess == CalendarAccess.GRANTED) {
            calendarAccess = CalendarAccess.NOT_GRANTED
        }
        onPauseOrDispose {}
    }
    SettingsScreen(
        uiState = uiState,
        canNotify = canNotify,
        onThemeChange = viewModel::setTheme,
        onRemindersChange = {
            viewModel.setReminders(it)
            if ((it.isEnabled || it.summaryAt != null) && context.mustAskToNotify()) {
                notificationRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onOpenNotificationSettings = { context.openNotificationSettings() },
        isAlarmMuted = isAlarmMuted,
        onTryAlarm = {
            isAlarmMuted = context.isAlarmMuted()
            if (context.mustAskToNotify()) {
                alarmRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.tryAlarm()
            }
        },
        calendarAccess = calendarAccess,
        onCalendarChange = {
            if (it.isEnabled && !context.canReadCalendar()) {
                calendarRequest.launch(Manifest.permission.READ_CALENDAR)
            } else {
                viewModel.setCalendar(it)
            }
        },
        onOpenAppSettings = { context.openAppSettings() },
        onConnectGoogle = { activity?.let(viewModel::connectGoogle) },
        onDisconnectGoogle = viewModel::disconnectGoogle,
        onBack = onBack,
        onIntroClick = onIntroClick,
        modifier = modifier,
        backup = { BackupRoute() },
        erase = { EraseRoute() },
    )
}

/** Also false when the user has blocked the app's notifications on an older Android version. */
private fun Context.canNotify() = NotificationManagerCompat.from(this).areNotificationsEnabled()

private fun Context.isAlarmMuted() =
    getSystemService(AudioManager::class.java).getStreamVolume(AudioManager.STREAM_ALARM) == 0

private fun Context.canReadCalendar() =
    ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

private fun Context.openNotificationSettings() = startActivity(
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
)

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    canNotify: Boolean,
    onThemeChange: (ThemePreference) -> Unit,
    onRemindersChange: (ReminderSettings) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    isAlarmMuted: Boolean,
    onTryAlarm: () -> Unit,
    calendarAccess: CalendarAccess,
    onCalendarChange: (CalendarSettings) -> Unit,
    onOpenAppSettings: () -> Unit,
    onConnectGoogle: () -> Unit,
    onDisconnectGoogle: () -> Unit,
    onBack: () -> Unit,
    onIntroClick: () -> Unit,
    modifier: Modifier = Modifier,
    backup: @Composable () -> Unit = {},
    erase: @Composable () -> Unit = {},
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .screenBackground()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconButton(R.drawable.ic_back, stringResource(R.string.action_back), onBack)
                Text(
                    text = stringResource(R.string.nav_settings),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            CardSection(title = stringResource(R.string.settings_appearance)) {
                SegmentedSelector(
                    options = ThemePreference.entries,
                    selected = uiState.theme,
                    label = { stringResource(it.label) },
                    onSelect = onThemeChange,
                )
                Text(
                    text = stringResource(R.string.settings_theme_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            CardSection(title = stringResource(R.string.settings_notifications)) {
                uiState.reminders?.let {
                    ReminderSettings(it, canNotify, onRemindersChange, onOpenNotificationSettings)
                    if (it.isEnabled && canNotify) AlarmSettings(it, isAlarmMuted, onRemindersChange, onTryAlarm)
                    SummarySettings(it, canNotify, onRemindersChange)
                }
            }
            CardSection(title = stringResource(R.string.settings_meetings)) {
                uiState.calendar?.let {
                    CalendarSettingsSection(it, uiState.calendars, calendarAccess, onCalendarChange, onOpenAppSettings)
                }
            }
            CardSection(title = stringResource(R.string.settings_account)) {
                AccountSection(uiState.account, onConnectGoogle, onDisconnectGoogle)
            }
            backup()
            erase()
            CardSection(title = stringResource(R.string.settings_privacy)) {
                InfoRow(R.string.settings_data_on_device, R.string.settings_data_on_device_body)
                InfoRow(R.string.settings_speech, R.string.settings_speech_body)
            }
            TextButton(onClick = onIntroClick, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.intro_again))
            }
        }
    }
}

@Composable
private fun ColumnScope.ReminderSettings(
    settings: ReminderSettings,
    canNotify: Boolean,
    onChange: (ReminderSettings) -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    val isOn = settings.isEnabled && canNotify
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isOn, role = Role.Switch) { onChange(settings.copy(isEnabled = it)) }
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val isBlocked = settings.isEnabled && !canNotify
        RowText(
            title = stringResource(R.string.settings_reminders),
            body = stringResource(if (isBlocked) R.string.settings_reminders_blocked else R.string.settings_reminders_body),
            modifier = Modifier.weight(1f),
        )
        Switch(checked = isOn, onCheckedChange = null)
    }
    if ((settings.isEnabled || settings.summaryAt != null) && !canNotify) {
        TextButton(onClick = onOpenNotificationSettings, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.settings_open_notifications))
        }
    }

    var isChoosing by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button) { isChoosing = true }
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowText(
            title = stringResource(R.string.settings_default_reminder),
            body = stringResource(R.string.settings_default_reminder_body),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = reminderLabel(settings.defaultMinutesBefore),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    if (isChoosing) {
        DefaultReminderDialog(
            selected = settings.defaultMinutesBefore,
            onSelect = {
                isChoosing = false
                onChange(settings.copy(defaultMinutesBefore = it))
            },
            onDismiss = { isChoosing = false },
        )
    }
}

@Composable
private fun ColumnScope.AlarmSettings(
    settings: ReminderSettings,
    isMuted: Boolean,
    onChange: (ReminderSettings) -> Unit,
    onTry: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = settings.isAlarm, role = Role.Switch) { onChange(settings.copy(isAlarm = it)) }
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val body = if (isMuted) R.string.settings_ring_muted else R.string.settings_ring_body
        RowText(stringResource(R.string.reminder_ring), stringResource(body), Modifier.weight(1f))
        Switch(checked = settings.isAlarm, onCheckedChange = null)
    }
    if (settings.isAlarm) {
        TextButton(onClick = onTry, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.settings_ring_try))
        }
    }
}

/** One notification that sums up the day. */
@Composable
private fun SummarySettings(settings: ReminderSettings, canNotify: Boolean, onChange: (ReminderSettings) -> Unit) {
    val time = settings.summaryAt
    val isOn = time != null && canNotify
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isOn, role = Role.Switch) {
                onChange(settings.copy(summaryAt = if (it) time ?: SuggestedSummaryTime else null))
            }
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val isBlocked = time != null && !canNotify
        RowText(
            title = stringResource(R.string.settings_summary),
            body = stringResource(if (isBlocked) R.string.settings_reminders_blocked else R.string.settings_summary_body),
            modifier = Modifier.weight(1f),
        )
        Switch(checked = isOn, onCheckedChange = null)
    }
    if (time == null || !canNotify) return
    var isPicking by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button) { isPicking = true }
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.settings_summary_time),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = time.toTimeText(),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    if (isPicking) {
        EventTimePicker(
            title = stringResource(R.string.settings_summary_time),
            initial = time,
            onPick = { onChange(settings.copy(summaryAt = it)) },
            onDismiss = { isPicking = false },
        )
    }
}

private val SuggestedSummaryTime = LocalTime.of(8, 0)

@Composable
private fun DefaultReminderDialog(selected: Int?, onSelect: (Int?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_default_reminder)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .selectableGroup(),
            ) {
                TimedReminderOptions.forEach { minutes ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = minutes == selected, role = Role.RadioButton) { onSelect(minutes) }
                            .heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = minutes == selected, onClick = null)
                        Text(text = reminderLabel(minutes), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
internal fun RowText(title: String, body: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Text only. Features that do not exist yet are labelled instead of getting a control that does nothing. */
@Composable
internal fun InfoRow(@StringRes title: Int, @StringRes body: Int, isComingSoon: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowText(stringResource(title), stringResource(body), Modifier.weight(1f))
        if (isComingSoon) {
            Text(
                text = stringResource(R.string.settings_coming_soon),
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@get:StringRes
private val ThemePreference.label: Int
    get() = when (this) {
        ThemePreference.SYSTEM -> R.string.settings_theme_system
        ThemePreference.LIGHT -> R.string.settings_theme_light
        ThemePreference.DARK -> R.string.settings_theme_dark
    }

@PreviewLightDark
@Composable
private fun SettingsPreview() {
    WhtTheme {
        SettingsScreen(
            uiState = SettingsUiState(ThemePreference.SYSTEM, ReminderSettings(), CalendarSettings()),
            canNotify = true,
            onThemeChange = {},
            onRemindersChange = {},
            onOpenNotificationSettings = {},
            isAlarmMuted = false,
            onTryAlarm = {},
            calendarAccess = CalendarAccess.NOT_GRANTED,
            onCalendarChange = {},
            onOpenAppSettings = {},
            onConnectGoogle = {},
            onDisconnectGoogle = {},
            onBack = {},
            onIntroClick = {},
        )
    }
}
