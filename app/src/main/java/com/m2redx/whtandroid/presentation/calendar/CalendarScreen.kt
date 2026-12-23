package com.m2redx.whtandroid.presentation.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.RoundIconButton
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toMonthName
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.eventTimeline
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

private val MaxContentWidth = 640.dp

@Composable
fun CalendarRoute(
    onEventClick: (EventItem) -> Unit,
    snackbarHostState: SnackbarHostState,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    uiState?.let {
        CalendarScreen(
            uiState = it,
            onDateClick = viewModel::selectDate,
            onPreviousMonthClick = viewModel::showPreviousMonth,
            onNextMonthClick = viewModel::showNextMonth,
            onCompletedChange = viewModel::setCompleted,
            onUpdateFailureShown = viewModel::onUpdateFailureShown,
            onEventClick = onEventClick,
            snackbarHostState = snackbarHostState,
            bottomPadding = bottomPadding,
            modifier = modifier,
        )
    }
}

/** @param bottomPadding height of whatever floats over the end of the list. */
@Composable
fun CalendarScreen(
    uiState: CalendarUiState,
    onDateClick: (LocalDate) -> Unit,
    onPreviousMonthClick: () -> Unit,
    onNextMonthClick: () -> Unit,
    onCompletedChange: (EventItem, Boolean) -> Unit,
    onUpdateFailureShown: () -> Unit,
    onEventClick: (EventItem) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
) {
    val updateFailedMessage = stringResource(R.string.timeline_update_failed)
    LaunchedEffect(uiState.updateFailed) {
        if (uiState.updateFailed) {
            snackbarHostState.showSnackbar(updateFailedMessage)
            onUpdateFailureShown()
        }
    }

    val fullWidth = Modifier
        .widthIn(max = MaxContentWidth)
        .fillMaxWidth()
    val contentWidth = fullWidth.padding(horizontal = 20.dp)
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding + 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "header") {
            MonthHeader(uiState.month, onPreviousMonthClick, onNextMonthClick, contentWidth)
        }
        item(key = "month") {
            // A little wider than the rest, so the first and last numbers line up with the text.
            MonthGrid(uiState, onDateClick, fullWidth.padding(horizontal = 13.dp))
        }
        item(key = "day") { DayHeader(uiState, contentWidth) }
        if (uiState.itemsByDate != null && uiState.selectedItems.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(R.string.calendar_empty_day),
                    modifier = contentWidth,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (uiState.selectedItems.isNotEmpty()) {
            eventTimeline(
                items = uiState.selectedItems,
                now = uiState.now.takeIf { uiState.selectedDate == uiState.today },
                onEventClick = onEventClick,
                onCompletedChange = onCompletedChange,
                rowModifier = contentWidth,
            )
        }
    }
}

@Composable
private fun MonthHeader(
    month: YearMonth,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val yearColor = MaterialTheme.colorScheme.onSurfaceVariant
        Text(
            text = buildAnnotatedString {
                append(month.toMonthName())
                withStyle(SpanStyle(color = yearColor)) { append(" ${month.year}") }
            },
            modifier = Modifier
                .weight(1f)
                .semantics {
                    heading()
                    // Read out after pressing one of the arrows.
                    liveRegion = LiveRegionMode.Polite
                },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        RoundIconButton(R.drawable.ic_previous, stringResource(R.string.calendar_previous_month), onPreviousClick)
        RoundIconButton(R.drawable.ic_next, stringResource(R.string.calendar_next_month), onNextClick)
    }
}

@Composable
private fun DayHeader(uiState: CalendarUiState, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(top = 24.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = uiState.selectedDate.toDayText(),
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (uiState.selectedItems.isNotEmpty()) {
            Text(
                text = stringResource(R.string.calendar_plan_count, uiState.selectedItems.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun CalendarPreview() {
    val today = LocalDate.of(2026, 12, 22)
    WhtTheme {
        Surface {
            CalendarScreen(
                uiState = CalendarUiState(today, today, LocalTime.NOON, itemsByDate = emptyMap()),
                onDateClick = {},
                onPreviousMonthClick = {},
                onNextMonthClick = {},
                onCompletedChange = { _, _ -> },
                onUpdateFailureShown = {},
                onEventClick = {},
                snackbarHostState = remember { SnackbarHostState() },
            )
        }
    }
}
