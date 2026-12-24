package com.m2redx.whtandroid.presentation.week

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.RoundIconButton
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.time.toShortDateText
import com.m2redx.whtandroid.domain.health.PeriodTotals
import com.m2redx.whtandroid.domain.health.WeekSummary
import com.m2redx.whtandroid.presentation.DetailHeader
import com.m2redx.whtandroid.presentation.health.toNumberText
import com.m2redx.whtandroid.presentation.profile.toWeightText
import java.time.LocalDate

@Composable
fun WeekRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: WeekViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    uiState?.let { WeekScreen(it, viewModel::showPrevious, viewModel::showNext, onBack, modifier) }
}

@Composable
internal fun WeekScreen(
    uiState: WeekUiState,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = uiState.summary
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
        topBar = { DetailHeader(stringResource(R.string.week_title), details = emptyList(), onBack) },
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
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIconButton(R.drawable.ic_previous, stringResource(R.string.week_previous), onPreviousClick)
                    Text(
                        text = stringResource(
                            R.string.week_range,
                            summary.from.toShortDateText(),
                            summary.from.plusDays(6).toShortDateText(),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    RoundIconButton(
                        R.drawable.ic_next,
                        stringResource(R.string.week_next),
                        onNextClick,
                        enabled = !uiState.isCurrent,
                    )
                }
                if (summary.to < summary.from.plusDays(6)) Note(stringResource(R.string.week_same_days))
                Totals(summary.current, summary.previous)
                Note(stringResource(R.string.week_averages))
            }
        }
    }
}

@Composable
private fun Totals(current: PeriodTotals, previous: PeriodTotals) {
    Total(R.string.week_plans, current, previous) {
        if (it.plans == 0) null else stringResource(R.string.week_plans_value, it.completedPlans, it.plans)
    }
    Total(R.string.week_workouts, current, previous) {
        if (it.workouts == 0) null else stringResource(R.string.week_workouts_value, it.workouts, it.sets)
    }
    Total(R.string.week_steps, current, previous) { it.averageSteps?.toDouble()?.toNumberText() }
    Total(R.string.week_food, current, previous) { totals ->
        totals.averageCalories?.let { stringResource(R.string.week_calories, it.toDouble().toNumberText()) }
    }
    Total(R.string.week_weight, current, previous) { totals ->
        totals.weight?.let { stringResource(R.string.body_kg, it.toWeightText()) }
    }
}

/** @param valueOf null when there is no record. */
@Composable
private fun Total(
    title: Int,
    current: PeriodTotals,
    previous: PeriodTotals,
    valueOf: @Composable (PeriodTotals) -> String?,
) = CardSection(title = stringResource(title)) {
    Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
        val value = valueOf(current)
        val nothing = stringResource(R.string.week_nothing)
        Text(
            text = value ?: nothing,
            style = MaterialTheme.typography.headlineSmall,
            color = if (value == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
        )
        Note(stringResource(R.string.week_last, valueOf(previous) ?: nothing.lowercase()))
    }
}

@Composable
private fun Note(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@PreviewLightDark
@Composable
private fun WeekPreview() {
    val monday = LocalDate.of(2026, 12, 21)
    WhtTheme {
        WeekScreen(
            uiState = WeekUiState(
                WeekSummary(
                    from = monday,
                    to = monday.plusDays(3),
                    current = PeriodTotals(12, 18, 3, 24, 7_420, 1_950, 70.5),
                    previous = PeriodTotals(9, 15, 2, 14, 6_100, null, 71.0),
                ),
                isCurrent = true,
            ),
            onPreviousClick = {},
            onNextClick = {},
            onBack = {},
        )
    }
}
