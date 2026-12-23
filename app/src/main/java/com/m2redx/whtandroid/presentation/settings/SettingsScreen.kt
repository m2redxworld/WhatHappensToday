package com.m2redx.whtandroid.presentation.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import com.m2redx.whtandroid.domain.model.ThemePreference

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(uiState = uiState, onThemeChange = viewModel::setTheme, onBack = onBack, modifier = modifier)
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onThemeChange: (ThemePreference) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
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
                InfoRow(R.string.settings_reminders, R.string.settings_reminders_body, isComingSoon = true)
                InfoRow(R.string.settings_default_reminder, R.string.settings_default_reminder_body, isComingSoon = true)
            }
            CardSection(title = stringResource(R.string.settings_account)) {
                InfoRow(R.string.settings_google, R.string.settings_google_body, isComingSoon = true)
            }
            CardSection(title = stringResource(R.string.settings_privacy)) {
                InfoRow(R.string.settings_data_on_device, R.string.settings_data_on_device_body)
                InfoRow(R.string.settings_speech, R.string.settings_speech_body)
            }
        }
    }
}

/** Text only. Features that do not exist yet are labelled instead of getting a control that does nothing. */
@Composable
private fun InfoRow(@StringRes title: Int, @StringRes body: Int, isComingSoon: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
        SettingsScreen(SettingsUiState(ThemePreference.SYSTEM), onThemeChange = {}, onBack = {})
    }
}
