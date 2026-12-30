package com.m2redx.whtandroid.presentation.habit

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.RoundIconButton
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.designsystem.theme.brandColors
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toMonthName
import com.m2redx.whtandroid.core.time.toShortDayName
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.RecurrenceRule
import com.m2redx.whtandroid.domain.plan.Habit
import com.m2redx.whtandroid.presentation.DetailHeader
import com.m2redx.whtandroid.presentation.calendar.toWeeks
import com.m2redx.whtandroid.presentation.navigation.HabitRoute
import com.m2redx.whtandroid.presentation.pet.scheduleText
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun HabitRoute(
    route: HabitRoute,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitViewModel = hiltViewModel<HabitViewModel, HabitViewModel.Factory> { it.create(route) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    uiState?.let { HabitScreen(it, onMonthsMove = viewModel::moveMonths, onBack = onBack, modifier = modifier) }
}

/** @param onMonthsMove gets -1 or 1. */
@Composable
internal fun HabitScreen(uiState: HabitUiState, onMonthsMove: (Long) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
        topBar = { DetailHeader(uiState.event.title, details = listOf(scheduleText(uiState.event)), onBack) },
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
                CardSection(title = stringResource(R.string.habit_streak)) { Streaks(uiState) }
                CardSection(title = stringResource(R.string.habit_history)) { Month(uiState, onMonthsMove) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Streaks(uiState: HabitUiState) {
    val habit = uiState.habit
    val unit = if (uiState.event.recurrence == RecurrenceRule.Daily) R.string.habit_days else R.string.habit_times
    FlowRow(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Streak(R.string.habit_current, stringResource(unit, habit.current))
        Streak(R.string.habit_best, stringResource(unit, habit.best))
    }
    val isOpenToday = uiState.today in habit.due && uiState.today !in habit.done
    if (isOpenToday && habit.current > 0) Note(stringResource(R.string.habit_open_today))
}

@Composable
private fun Streak(@StringRes label: Int, value: String) = Column(Modifier.semantics(mergeDescendants = true) {}) {
    Text(text = value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
    Note(stringResource(label))
}

@Composable
private fun Month(uiState: HabitUiState, onMonthsMove: (Long) -> Unit) {
    val month = uiState.month
    Row(verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(
            R.drawable.ic_previous,
            stringResource(R.string.calendar_previous_month),
            onClick = { onMonthsMove(-1) },
            enabled = uiState.canGoBack,
        )
        val due = uiState.habit.due.filter { YearMonth.from(it) == month }
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = "${month.toMonthName()} ${month.year}", style = MaterialTheme.typography.titleMedium)
            if (due.isNotEmpty()) {
                Note(stringResource(R.string.habit_month_total, due.size, due.count { it in uiState.habit.done }))
            }
        }
        RoundIconButton(
            R.drawable.ic_next,
            stringResource(R.string.calendar_next_month),
            onClick = { onMonthsMove(1) },
            enabled = uiState.canGoForward,
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Every day already says its weekday to screen readers.
        Row(modifier = Modifier.clearAndSetSemantics {}) {
            DayOfWeek.entries.forEach {
                Text(
                    text = it.toShortDayName(),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
        val due = uiState.habit.due.toSet()
        month.toWeeks().forEach { week ->
            Row {
                week.forEach { date ->
                    if (date == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        val state = when {
                            date in uiState.habit.done -> DayState.DONE
                            date !in due -> DayState.NOT_DUE
                            date == uiState.today -> DayState.OPEN
                            else -> DayState.MISSED
                        }
                        Day(date, state, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private enum class DayState(@param:StringRes val label: Int?) {
    DONE(R.string.habit_done),
    MISSED(R.string.habit_missed),
    OPEN(R.string.habit_open_day),
    NOT_DUE(null),
}

@Composable
private fun Day(date: LocalDate, state: DayState, modifier: Modifier = Modifier) {
    val description = state.label?.let { "${date.toDayText()}, ${stringResource(it)}" }
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    Box(modifier = modifier.heightIn(min = 40.dp), contentAlignment = Alignment.Center) {
        val shape = when (state) {
            DayState.DONE -> Modifier.background(MaterialTheme.brandColors.accent, CircleShape)
            DayState.OPEN -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
            DayState.MISSED -> Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            DayState.NOT_DUE -> Modifier
        }
        Box(
            modifier = Modifier
                .size(36.dp)
                .then(shape)
                .clearAndSetSemantics { if (description != null) contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = when (state) {
                    DayState.DONE -> Color.White
                    DayState.OPEN -> MaterialTheme.colorScheme.onSurface
                    DayState.MISSED -> mutedColor
                    DayState.NOT_DUE -> mutedColor.copy(alpha = 0.5f)
                },
                // Not told by colour alone.
                textDecoration = if (state == DayState.MISSED) TextDecoration.LineThrough else null,
                maxLines = 1,
            )
        }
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
private fun HabitPreview() {
    val today = LocalDate.of(2026, 12, 24)
    val due = (1L..24L).map { today.minusDays(24 - it) }
    val event = Event(
        id = "e", title = "Kitap oku", description = null, type = EventType.ROUTINE, startAt = 0, endAt = null,
        isAllDay = false, timezone = "Europe/Istanbul", recurrenceRule = "FREQ=DAILY", reminderMinutesBefore = null,
        isCompleted = false, createdAt = 0, updatedAt = 0,
    )
    WhtTheme {
        HabitScreen(
            uiState = HabitUiState(event, Habit(due, due.toSet() - due[5] - today, today), today, YearMonth.from(today)),
            onMonthsMove = {},
            onBack = {},
        )
    }
}
