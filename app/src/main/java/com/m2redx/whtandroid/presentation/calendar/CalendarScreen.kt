package com.m2redx.whtandroid.presentation.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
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
import com.m2redx.whtandroid.presentation.EventMenuActions
import com.m2redx.whtandroid.presentation.EventTimeline
import com.m2redx.whtandroid.presentation.LoadedDays
import com.m2redx.whtandroid.presentation.dateOfPage
import com.m2redx.whtandroid.presentation.rememberDayPagerState
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

private val MaxContentWidth = 640.dp

/** @param onDateShown called with the selected day, or null for today. */
@Composable
fun CalendarRoute(
    onSearchClick: () -> Unit,
    onEventClick: (EventItem) -> Unit,
    menuActions: EventMenuActions,
    onDateShown: (LocalDate?) -> Unit,
    snackbarHostState: SnackbarHostState,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    uiState?.let { state ->
        LaunchedEffect(state.selectedDate, state.today) {
            onDateShown(state.selectedDate.takeIf { it != state.today })
        }
        CalendarScreen(
            uiState = state,
            onSearchClick = onSearchClick,
            onDateSelect = viewModel::selectDate,
            onPreviousMonthClick = viewModel::showPreviousMonth,
            onNextMonthClick = viewModel::showNextMonth,
            onCompletedChange = viewModel::setCompleted,
            onUpdateFailureShown = viewModel::onUpdateFailureShown,
            onEventClick = onEventClick,
            menuActions = menuActions,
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
    onSearchClick: () -> Unit,
    onDateSelect: (LocalDate) -> Unit,
    onPreviousMonthClick: () -> Unit,
    onNextMonthClick: () -> Unit,
    onCompletedChange: (EventItem, Boolean) -> Unit,
    onUpdateFailureShown: () -> Unit,
    onEventClick: (EventItem) -> Unit,
    menuActions: EventMenuActions,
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

    // Out here because the list below drops the pager while it is scrolled out of view.
    val pagerState = rememberDayPagerState(uiState.selectedDate, onDateSelect)
    val fullWidth = Modifier
        .widthIn(max = MaxContentWidth)
        .fillMaxWidth()
    val contentWidth = fullWidth.padding(horizontal = 20.dp)
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding + 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "search") { SearchButton(onSearchClick, contentWidth.padding(bottom = 14.dp)) }
        item(key = "header") {
            MonthHeader(uiState.month, onPreviousMonthClick, onNextMonthClick, contentWidth)
        }
        item(key = "month") {
            // A little wider than the rest, so the first and last numbers line up with the text.
            MonthGrid(uiState, onDateSelect, fullWidth.padding(horizontal = 13.dp))
        }
        item(key = "day") {
            HorizontalPager(
                state = pagerState,
                // Leaves room to swipe on days with little or nothing planned.
                modifier = fullWidth.heightIn(min = 280.dp),
                verticalAlignment = Alignment.Top,
                key = { it },
            ) { page ->
                val date = dateOfPage(page)
                DayPlan(
                    date = date,
                    items = uiState.days[date],
                    now = uiState.now.takeIf { date == uiState.today },
                    today = uiState.today,
                    onEventClick = onEventClick,
                    menuActions = menuActions,
                    onCompletedChange = onCompletedChange,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
    }
}

/** @param items null while they are being loaded. */
@Composable
private fun DayPlan(
    date: LocalDate,
    items: List<EventItem>?,
    now: LocalTime?,
    today: LocalDate,
    onEventClick: (EventItem) -> Unit,
    menuActions: EventMenuActions,
    onCompletedChange: (EventItem, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        DayHeader(date, planCount = items.orEmpty().size)
        when {
            items == null -> Unit
            items.isEmpty() -> Text(
                text = stringResource(R.string.calendar_empty_day),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> EventTimeline(items, now, today, onEventClick, menuActions, onCompletedChange)
        }
    }
}

/** Looks like the field that it opens. */
@Composable
private fun SearchButton(onClick: () -> Unit, modifier: Modifier = Modifier) = Surface(
    onClick = onClick,
    modifier = modifier.semantics { role = Role.Button },
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_search), contentDescription = null)
        Text(stringResource(R.string.search_open), style = MaterialTheme.typography.bodyLarge)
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
private fun DayHeader(date: LocalDate, planCount: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(top = 24.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = date.toDayText(),
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (planCount > 0) {
            Text(
                text = stringResource(R.string.calendar_plan_count, planCount),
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
                uiState = CalendarUiState(today, today, LocalTime.NOON, LoadedDays(today, today, emptyMap())),
                onSearchClick = {},
                onDateSelect = {},
                onPreviousMonthClick = {},
                onNextMonthClick = {},
                onCompletedChange = { _, _ -> },
                onUpdateFailureShown = {},
                onEventClick = {},
                menuActions = EventMenuActions(),
                snackbarHostState = remember { SnackbarHostState() },
            )
        }
    }
}
