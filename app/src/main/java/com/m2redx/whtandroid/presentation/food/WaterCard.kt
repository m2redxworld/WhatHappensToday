package com.m2redx.whtandroid.presentation.food

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.RoundIconButton
import com.m2redx.whtandroid.core.designsystem.component.singleChoice
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.domain.health.ProgressPoint
import com.m2redx.whtandroid.domain.model.WaterGoals
import com.m2redx.whtandroid.presentation.health.ProgressChart
import java.time.LocalDate

/**
 * The water of [date], and on request that of the week before it.
 *
 * @param glasses by day.
 * @param goal glasses a day, or null when none was chosen.
 * @param onAdd gets a negative number to take away.
 */
@Composable
internal fun WaterCard(
    glasses: Map<LocalDate, Int>,
    date: LocalDate,
    goal: Int?,
    onAdd: (Int) -> Unit,
    onGoalChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isWeekShown by rememberSaveable { mutableStateOf(false) }
    var isChoosingGoal by rememberSaveable { mutableStateOf(false) }
    val drunk = glasses[date] ?: 0

    CardSection(title = stringResource(R.string.water_title), modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(
                    text = if (goal == null) glassesText(drunk) else stringResource(R.string.water_of_goal, drunk, goal),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (goal != null && drunk >= goal) {
                    Text(
                        text = stringResource(R.string.water_goal_reached),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            RoundIconButton(
                icon = R.drawable.ic_remove,
                contentDescription = stringResource(R.string.water_remove),
                onClick = { onAdd(-1) },
                enabled = drunk > 0,
            )
            FilledIconButton(onClick = { onAdd(1) }) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.water_add))
            }
        }
        if (goal != null) {
            LinearProgressIndicator(
                progress = { (drunk.toFloat() / goal).coerceAtMost(1f) },
                // The text above says the same.
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics {},
                drawStopIndicator = {},
            )
        }
        if (isWeekShown) WaterWeek(glasses, date, goal)
        FlowRow(modifier = Modifier.align(Alignment.End)) {
            TextButton(onClick = { isChoosingGoal = true }) {
                Text(stringResource(if (goal == null) R.string.water_set_goal else R.string.water_change_goal))
            }
            TextButton(onClick = { isWeekShown = !isWeekShown }) {
                Text(stringResource(if (isWeekShown) R.string.water_hide_week else R.string.water_show_week))
            }
        }
    }

    if (isChoosingGoal) {
        GoalDialog(
            goal = goal,
            onChoose = {
                isChoosingGoal = false
                onGoalChange(it)
            },
            onDismiss = { isChoosingGoal = false },
        )
    }
}

@Composable
private fun WaterWeek(glasses: Map<LocalDate, Int>, date: LocalDate, goal: Int?) {
    val from = date.minusDays(DAYS_IN_CHART - 1)
    val points = remember(glasses, date) {
        List(DAYS_IN_CHART.toInt()) { from.plusDays(it.toLong()) }.map { ProgressPoint(it, (glasses[it] ?: 0).toDouble()) }
    }
    var pickedDate by remember(date) { mutableStateOf(date) }
    val selected = points.first { it.date == pickedDate }
    val previousLabel = stringResource(R.string.water_previous_day)
    val nextLabel = stringResource(R.string.water_next_day)
    fun step(label: String, to: LocalDate) = CustomAccessibilityAction(label) {
        pickedDate = to
        true
    }

    Text(
        text = "${selected.date.toDayText()} · ${glassesText(selected.value.toInt())}",
        // The chart itself cannot be read aloud, so its days are stepped through here.
        modifier = Modifier.semantics {
            liveRegion = LiveRegionMode.Polite
            customActions = listOfNotNull(
                if (pickedDate > from) step(previousLabel, pickedDate.minusDays(1)) else null,
                if (pickedDate < date) step(nextLabel, pickedDate.plusDays(1)) else null,
            )
        },
        style = MaterialTheme.typography.bodyMedium,
    )
    ProgressChart(
        points = points,
        from = from,
        to = date,
        isLine = false,
        selected = selected,
        onSelect = { pickedDate = it.date },
        daysBetweenLabels = 2,
        goal = goal?.toDouble(),
    )
    if (goal != null) {
        Text(
            text = stringResource(R.string.water_goal_line, goal),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun GoalDialog(goal: Int?, onChoose: (Int?) -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.rhythm_water)) },
    text = {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WaterGoals.forEach {
                FilterChip(
                    selected = it == goal,
                    onClick = { onChoose(it) },
                    label = { Text(glassesText(it)) },
                    modifier = Modifier.singleChoice(),
                )
            }
        }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    dismissButton = {
        if (goal != null) {
            TextButton(onClick = { onChoose(null) }) { Text(stringResource(R.string.water_no_goal)) }
        }
    },
)

@Composable
private fun glassesText(glasses: Int) = stringResource(R.string.rhythm_glasses, glasses)

internal const val DAYS_IN_CHART = 7L

@PreviewLightDark
@Composable
private fun WaterPreview() {
    val today = LocalDate.of(2026, 12, 24)
    WhtTheme {
        Surface {
            WaterCard(mapOf(today to 5), today, goal = 8, onAdd = {}, onGoalChange = {})
        }
    }
}
