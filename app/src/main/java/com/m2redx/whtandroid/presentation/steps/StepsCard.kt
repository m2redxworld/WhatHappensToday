package com.m2redx.whtandroid.presentation.steps

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.EmptyCard
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.health.ProgressPoint
import com.m2redx.whtandroid.domain.model.StepsAccess
import com.m2redx.whtandroid.presentation.health.ProgressChart
import com.m2redx.whtandroid.presentation.health.toNumberText
import java.time.LocalDate

/** @property wasRefused asked for before without success. Android stops asking then, so the settings are offered. */
data class StepsUiState(
    val access: StepsAccess,
    val byDate: Map<LocalDate, Long> = emptyMap(),
    val hasFailed: Boolean = false,
    val wasRefused: Boolean = false,
)

class StepsActions(
    val onAllowClick: () -> Unit = {},
    val onSettingsClick: () -> Unit = {},
    val onInstallClick: () -> Unit = {},
)

/** Steps of [date], and of the week that ends with it. */
@Composable
internal fun StepsCard(
    state: StepsUiState,
    date: LocalDate,
    actions: StepsActions,
    onDateChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(R.string.steps_title)
    when (state.access) {
        StepsAccess.UNSUPPORTED -> EmptyCard(title, modifier, note = stringResource(R.string.steps_unsupported))
        StepsAccess.NEEDS_UPDATE -> EmptyCard(
            title = title,
            modifier = modifier,
            note = stringResource(R.string.steps_needs_update),
            action = stringResource(R.string.steps_install),
            onClick = actions.onInstallClick,
        )
        StepsAccess.NOT_ALLOWED -> if (state.wasRefused) {
            EmptyCard(
                title = title,
                modifier = modifier,
                note = stringResource(R.string.steps_refused),
                action = stringResource(R.string.steps_open_settings),
                onClick = actions.onSettingsClick,
            )
        } else {
            EmptyCard(title, modifier, action = stringResource(R.string.steps_allow), onClick = actions.onAllowClick)
        }
        StepsAccess.ALLOWED -> when {
            state.hasFailed -> EmptyCard(title, modifier, note = stringResource(R.string.steps_failed))
            state.byDate.keys.none { it in date.minusDays(DAYS_IN_CHART - 1)..date } ->
                EmptyCard(title, modifier, note = stringResource(R.string.steps_none))
            else -> CardSection(title = title, modifier = modifier) { Steps(state.byDate, date, onDateChange) }
        }
    }
}

@Composable
private fun Steps(byDate: Map<LocalDate, Long>, date: LocalDate, onDateChange: (LocalDate) -> Unit) {
    val steps = byDate[date]
    if (steps == null) {
        Note(stringResource(R.string.steps_none))
    } else {
        Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
            Text(
                text = steps.toDouble().toNumberText(),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.steps_unit),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val from = date.minusDays(DAYS_IN_CHART - 1)
    val week = remember(byDate, date) {
        byDate.filterKeys { it in from..date }.map { (day, count) -> ProgressPoint(day, count.toDouble()) }
            .sortedBy { it.date }
    }
    // A single bar says no more than the number above.
    if (week.size > 1) {
        ProgressChart(
            points = week,
            from = from,
            to = date,
            isLine = false,
            selected = week.find { it.date == date },
            onSelect = { onDateChange(it.date) },
            daysBetweenLabels = 2,
        )
    }
}

@Composable
private fun Note(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodyLarge,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

private const val DAYS_IN_CHART = 7L

@PreviewLightDark
@Composable
private fun StepsPreview() {
    val today = LocalDate.of(2026, 12, 24)
    WhtTheme {
        Surface {
            StepsCard(
                state = StepsUiState(StepsAccess.ALLOWED, List(7) { today.minusDays(it.toLong()) to 4_000L + it * 900 }.toMap()),
                date = today,
                actions = StepsActions(),
                onDateChange = {},
            )
        }
    }
}
