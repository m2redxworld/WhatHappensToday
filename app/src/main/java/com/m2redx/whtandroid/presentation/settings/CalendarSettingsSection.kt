package com.m2redx.whtandroid.presentation.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.domain.model.CalendarSettings
import com.m2redx.whtandroid.domain.model.DeviceCalendar

enum class CalendarAccess {
    GRANTED,
    NOT_GRANTED,

    /** The user has just said no. Android may not ask again, so offer the way through its settings. */
    REFUSED,
}

@Composable
internal fun ColumnScope.CalendarSettingsSection(
    settings: CalendarSettings,
    calendars: List<DeviceCalendar>,
    access: CalendarAccess,
    onChange: (CalendarSettings) -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    val isOn = settings.isEnabled && access == CalendarAccess.GRANTED
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isOn, role = Role.Switch) { onChange(settings.copy(isEnabled = it)) }
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowText(
            title = stringResource(R.string.settings_calendar),
            body = stringResource(
                if (access == CalendarAccess.REFUSED) R.string.settings_calendar_refused else R.string.settings_calendar_body,
            ),
            modifier = Modifier.weight(1f),
        )
        Switch(checked = isOn, onCheckedChange = null)
    }
    if (access == CalendarAccess.REFUSED) {
        TextButton(onClick = onOpenAppSettings, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.capture_open_permissions))
        }
    }
    if (!isOn) return

    var isChoosing by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(enabled = calendars.isNotEmpty(), role = Role.Button) { isChoosing = true }
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowText(
            title = stringResource(R.string.settings_calendars),
            body = stringResource(
                if (calendars.isEmpty()) R.string.settings_calendars_none else R.string.settings_calendars_body,
            ),
            modifier = Modifier.weight(1f),
        )
        if (calendars.isNotEmpty()) {
            Text(
                text = stringResource(R.string.settings_calendars_selected, calendars.count(settings::includes)),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
    // The phone fetches a new account's calendars on its own time and does not say when it is done.
    Text(
        text = stringResource(R.string.settings_calendars_wait),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (isChoosing) CalendarsDialog(settings, calendars, onChange, onDismiss = { isChoosing = false })
}

@Composable
private fun CalendarsDialog(
    settings: CalendarSettings,
    calendars: List<DeviceCalendar>,
    onChange: (CalendarSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_calendars)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                calendars.forEach { calendar ->
                    val isIncluded = settings.includes(calendar)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(value = isIncluded, role = Role.Checkbox) {
                                val current = calendars.filter(settings::includes).map { it.id }.toSet()
                                onChange(
                                    settings.copy(selectedIds = if (it) current + calendar.id else current - calendar.id),
                                )
                            }
                            .heightIn(min = 56.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = isIncluded, onCheckedChange = null)
                        // The main calendar of an account is often named after it.
                        if (calendar.account == calendar.name || calendar.account.isEmpty()) {
                            Text(text = calendar.name, style = MaterialTheme.typography.titleMedium)
                        } else {
                            RowText(title = calendar.name, body = calendar.account)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) } },
    )
}
