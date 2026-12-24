package com.m2redx.whtandroid.presentation.cycle

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toShortDateText
import com.m2redx.whtandroid.domain.model.Period
import com.m2redx.whtandroid.domain.repository.CycleSettings
import com.m2redx.whtandroid.presentation.DetailHeader
import com.m2redx.whtandroid.presentation.mustAskToNotify
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun CycleRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: CycleViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // The settings screen tells when reminders are blocked.
    val notificationRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    uiState?.let {
        CycleScreen(
            uiState = it,
            actions = CycleActions(
                onSettingsChange = { settings ->
                    viewModel.setSettings(settings)
                    if (settings.isOn && settings.reminds && context.mustAskToNotify()) {
                        notificationRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onSave = viewModel::savePeriod,
                onRemove = viewModel::removePeriod,
                onRemoveAll = viewModel::removeAll,
                onFailureShown = viewModel::onFailureShown,
                onBack = onBack,
            ),
            modifier = modifier,
        )
    }
}

class CycleActions(
    val onSettingsChange: (CycleSettings) -> Unit = {},
    val onSave: (Period, Period?) -> Unit = { _, _ -> },
    val onRemove: (Period) -> Unit = {},
    val onRemoveAll: () -> Unit = {},
    val onFailureShown: () -> Unit = {},
    val onBack: () -> Unit = {},
)

@Composable
internal fun CycleScreen(uiState: CycleUiState, actions: CycleActions, modifier: Modifier = Modifier) {
    val snackbarHostState = remember { SnackbarHostState() }
    val failedMessage = stringResource(R.string.form_failed)
    LaunchedEffect(uiState.hasFailed) {
        if (uiState.hasFailed) {
            snackbarHostState.showSnackbar(failedMessage)
            actions.onFailureShown()
        }
    }
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
        topBar = { DetailHeader(stringResource(R.string.cycle_title), details = emptyList(), actions.onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                if (uiState.settings.isOn) Tracking(uiState, actions) else Introduction(uiState.settings, actions)
            }
        }
    }
}

@Composable
private fun Introduction(settings: CycleSettings, actions: CycleActions) {
    CardSection(title = stringResource(R.string.cycle_what)) {
        Text(text = stringResource(R.string.cycle_what_body), style = MaterialTheme.typography.bodyLarge)
        Note(stringResource(R.string.cycle_privacy))
        Button(
            onClick = { actions.onSettingsChange(settings.copy(isOn = true)) },
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(stringResource(R.string.cycle_turn_on))
        }
    }
}

@Composable
private fun Tracking(uiState: CycleUiState, actions: CycleActions) {
    val today = uiState.today
    val settings = uiState.settings
    var isAdding by rememberSaveable { mutableStateOf(false) }
    var editedStart by rememberSaveable { mutableStateOf<Long?>(null) }
    var isRemovingAll by rememberSaveable { mutableStateOf(false) }

    CardSection(title = stringResource(R.string.cycle_next)) {
        Forecast(uiState)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val ongoing = uiState.ongoing
            if (ongoing != null) {
                Button(onClick = { actions.onSave(ongoing.copy(end = today), ongoing) }) {
                    Text(stringResource(R.string.cycle_ended_today))
                }
            } else if (uiState.canSave(Period(today), null)) {
                Button(onClick = { actions.onSave(Period(today), null) }) {
                    Text(stringResource(R.string.cycle_started_today))
                }
            }
            TextButton(onClick = { isAdding = true }) { Text(stringResource(R.string.cycle_add_other)) }
        }
        Note(stringResource(R.string.cycle_estimate))
    }
    if (uiState.periods.isNotEmpty()) {
        CardSection(title = stringResource(R.string.cycle_entered)) {
            Column { uiState.periods.forEach { PeriodRow(it, today) { editedStart = it.start.toEpochDay() } } }
        }
    }
    CardSection(title = stringResource(R.string.nav_settings)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = settings.reminds, role = Role.Switch) {
                    actions.onSettingsChange(settings.copy(reminds = it))
                }
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.cycle_remind), style = MaterialTheme.typography.titleMedium)
                Note(stringResource(R.string.cycle_remind_body))
            }
            Switch(checked = settings.reminds, onCheckedChange = null)
        }
        FlowRow(modifier = Modifier.align(Alignment.End)) {
            if (uiState.periods.isNotEmpty()) {
                TextButton(onClick = { isRemovingAll = true }) { Text(stringResource(R.string.cycle_remove_all)) }
            }
            TextButton(onClick = { actions.onSettingsChange(settings.copy(isOn = false)) }) {
                Text(stringResource(R.string.cycle_turn_off))
            }
        }
    }
    Note(stringResource(R.string.cycle_privacy))

    val edited = uiState.periods.find { it.start.toEpochDay() == editedStart }
    if (isAdding || edited != null) {
        val close = {
            isAdding = false
            editedStart = null
        }
        PeriodDialog(
            initial = edited,
            today = today,
            canSave = { uiState.canSave(it, edited) },
            onSave = {
                close()
                actions.onSave(it, edited)
            },
            onRemove = {
                close()
                edited?.let(actions.onRemove)
            },
            onDismiss = close,
        )
    }
    if (isRemovingAll) {
        AlertDialog(
            onDismissRequest = { isRemovingAll = false },
            title = { Text(stringResource(R.string.cycle_remove_all_title)) },
            text = { Text(stringResource(R.string.cycle_remove_all_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        isRemovingAll = false
                        actions.onRemoveAll()
                    },
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { isRemovingAll = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun ColumnScope.Forecast(uiState: CycleUiState) {
    val forecast = uiState.forecast
    if (forecast == null) {
        val text = if (uiState.periods.isEmpty()) R.string.cycle_none else R.string.cycle_outdated
        Text(text = stringResource(text), style = MaterialTheme.typography.bodyLarge)
        return
    }
    val days = ChronoUnit.DAYS.between(uiState.today, forecast.nextStart).toInt()
    Column {
        Text(text = forecast.nextStart.toDayText(), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = when {
                days > 0 -> stringResource(R.string.cycle_days_left, days)
                days == 0 -> stringResource(R.string.cycle_expected_today)
                else -> stringResource(R.string.cycle_days_past, -days)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    val averages = if (forecast.isPersonal) R.string.cycle_averages else R.string.cycle_assumed
    Note(stringResource(averages, forecast.cycleDays, forecast.periodDays))
}

@Composable
private fun PeriodRow(period: Period, today: LocalDate, onClick: () -> Unit) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.small)
        .clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 48.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    val end = period.end
    Text(
        text = when {
            end != null -> stringResource(R.string.cycle_range, period.start.toShortDateText(), end.toShortDateText())
            period.isOngoing(today) -> stringResource(R.string.cycle_ongoing, period.start.toShortDateText())
            else -> stringResource(R.string.cycle_no_end, period.start.toShortDateText())
        },
        modifier = Modifier.weight(1f),
        style = MaterialTheme.typography.bodyLarge,
    )
    if (end != null) Note(stringResource(R.string.cycle_days, ChronoUnit.DAYS.between(period.start, end).toInt() + 1))
    Icon(painterResource(R.drawable.ic_next), contentDescription = null)
}

@Composable
private fun Note(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@PreviewLightDark
@Composable
private fun CyclePreview() {
    val today = LocalDate.of(2026, 12, 24)
    val periods = List(3) { today.minusDays(10 + 28L * it) }.map { Period(it, it.plusDays(4)) }
    WhtTheme { CycleScreen(CycleUiState(today, CycleSettings(isOn = true), periods), CycleActions()) }
}
