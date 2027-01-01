package com.m2redx.whtandroid.presentation.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.RoundIconButton
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.designsystem.theme.brandColors
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.EventMenuActions
import com.m2redx.whtandroid.presentation.LoadedDays
import com.m2redx.whtandroid.presentation.ProfilePicture
import com.m2redx.whtandroid.presentation.dateOfPage
import com.m2redx.whtandroid.presentation.eventTimeline
import com.m2redx.whtandroid.presentation.relativeDayText
import com.m2redx.whtandroid.presentation.rememberDayPagerState
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** Keeps lines readable on tablets and in landscape. */
private val MaxContentWidth = 640.dp

/** Above this, separate progress segments become too thin to read. */
private const val MAX_PROGRESS_SEGMENTS = 10

/**
 * @param requestedDate a day to go to.
 * @param onDateShown called with the day on screen, or null for today.
 */
@Composable
fun TodayRoute(
    requestedDate: LocalDate?,
    onRequestedDateShown: () -> Unit,
    onEventClick: (EventItem) -> Unit,
    menuActions: EventMenuActions,
    onWeekClick: () -> Unit,
    onSuggestionsClick: () -> Unit,
    onSharedListClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onDateShown: (LocalDate?) -> Unit,
    snackbarHostState: SnackbarHostState,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    uiState?.let { state ->
        LaunchedEffect(requestedDate) {
            requestedDate?.let {
                viewModel.selectDate(it)
                onRequestedDateShown()
            }
        }
        LaunchedEffect(state.selectedDate, state.today) {
            onDateShown(state.selectedDate.takeIf { it != state.today })
        }
        TodayScreen(
            uiState = state,
            onDateChange = viewModel::selectDate,
            onCompletedChange = viewModel::setCompleted,
            onUpdateFailureShown = viewModel::onUpdateFailureShown,
            onEventClick = onEventClick,
            menuActions = menuActions,
            onWeekClick = onWeekClick,
            onSuggestionsClick = onSuggestionsClick,
            onSharedListClick = onSharedListClick,
            onProfileClick = onProfileClick,
            onSettingsClick = onSettingsClick,
            snackbarHostState = snackbarHostState,
            bottomPadding = bottomPadding,
            modifier = modifier,
        )
    }
}

/** @param bottomPadding height of whatever floats over the end of the list. */
@Composable
fun TodayScreen(
    uiState: TodayUiState,
    onDateChange: (LocalDate) -> Unit,
    onCompletedChange: (EventItem, Boolean) -> Unit,
    onUpdateFailureShown: () -> Unit,
    onEventClick: (EventItem) -> Unit,
    menuActions: EventMenuActions,
    onWeekClick: () -> Unit,
    onSuggestionsClick: () -> Unit,
    onSharedListClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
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

    HorizontalPager(
        state = rememberDayPagerState(uiState.selectedDate, onDateChange),
        modifier = modifier.fillMaxSize(),
        key = { it },
    ) { page ->
        DayPage(
            uiState = uiState,
            date = dateOfPage(page),
            onTodayClick = { onDateChange(uiState.today) },
            onCompletedChange = onCompletedChange,
            onEventClick = onEventClick,
            menuActions = menuActions,
            onWeekClick = onWeekClick,
            onSuggestionsClick = onSuggestionsClick,
            onSharedListClick = onSharedListClick,
            onProfileClick = onProfileClick,
            onSettingsClick = onSettingsClick,
            bottomPadding = bottomPadding,
        )
    }
}

@Composable
private fun DayPage(
    uiState: TodayUiState,
    date: LocalDate,
    onTodayClick: () -> Unit,
    onCompletedChange: (EventItem, Boolean) -> Unit,
    onEventClick: (EventItem) -> Unit,
    menuActions: EventMenuActions,
    onWeekClick: () -> Unit,
    onSuggestionsClick: () -> Unit,
    onSharedListClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    bottomPadding: Dp,
) {
    val isToday = date == uiState.today
    val items = uiState.days[date]
    val contentWidth = Modifier
        .widthIn(max = MaxContentWidth)
        .fillMaxWidth()
        .padding(horizontal = 20.dp)

    fun LazyListScope.leftovers() {
        if (!isToday || uiState.leftovers.isEmpty()) return
        item(key = "leftovers") {
            Leftovers(
                items = uiState.leftovers,
                today = uiState.today,
                onEventClick = onEventClick,
                onCompletedChange = onCompletedChange,
                menuActions = menuActions,
                modifier = contentWidth.padding(bottom = 22.dp),
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding + 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "header") {
            Header(date, uiState.today, uiState.profile, onTodayClick, onProfileClick, onSettingsClick, contentWidth)
        }
        if (items != null) {
            if (items.isEmpty()) {
                item(key = "empty") { EmptyDay(isToday, contentWidth) }
                if (isToday) item(key = "week") { DayLinks(onSuggestionsClick, onWeekClick, onSharedListClick.takeIf { uiState.hasSharedList }, contentWidth) }
                leftovers()
            } else {
                item(key = "summary") {
                    DaySummary(
                        items = items,
                        next = uiState.nextItemOn(date),
                        now = uiState.now.takeIf { isToday },
                        modifier = contentWidth.padding(bottom = if (isToday) 4.dp else 26.dp),
                    )
                }
                if (isToday) item(key = "week") { DayLinks(onSuggestionsClick, onWeekClick, onSharedListClick.takeIf { uiState.hasSharedList }, contentWidth.padding(bottom = 8.dp)) }
                leftovers()
                eventTimeline(
                    items = items,
                    now = uiState.now.takeIf { isToday },
                    today = uiState.today,
                    onEventClick = onEventClick,
                    menuActions = menuActions,
                    onCompletedChange = onCompletedChange,
                    rowModifier = contentWidth,
                )
            }
        }
        if (isToday && uiState.undatedItems.isNotEmpty()) {
            item(key = "undated-title") {
                Text(
                    text = stringResource(R.string.today_undated_title),
                    modifier = contentWidth
                        .padding(top = 12.dp, bottom = 16.dp)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            eventTimeline(
                items = uiState.undatedItems,
                now = null,
                today = uiState.today,
                onEventClick = onEventClick,
                menuActions = menuActions,
                onCompletedChange = onCompletedChange,
                rowModifier = contentWidth,
            )
        }
    }
}

@Composable
private fun Header(
    date: LocalDate,
    today: LocalDate,
    profile: Profile?,
    onTodayClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isToday = date == today
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val profileLabel = stringResource(R.string.profile_title)
            ProfilePicture(
                photoPath = profile?.photoPath,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onProfileClick)
                    .semantics { contentDescription = profileLabel },
            )
            Column(modifier = Modifier.weight(1f)) {
                if (isToday) {
                    Text(
                        text = date.toDayText(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = when {
                        !isToday -> relativeDayText(date, today)
                        else -> (profile?.firstName ?: profile?.name)
                            ?.let { stringResource(R.string.today_greeting_name, it) }
                            ?: stringResource(R.string.today_greeting)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!isToday) {
                FilledTonalButton(onClick = onTodayClick, contentPadding = PaddingValues(horizontal = 16.dp)) {
                    Text(stringResource(R.string.today_return))
                }
            }
            RoundIconButton(R.drawable.ic_settings, stringResource(R.string.nav_settings), onSettingsClick)
        }
        val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
        Text(
            text = buildAnnotatedString {
                if (isToday) {
                    withStyle(SpanStyle(color = mutedColor)) { append(stringResource(R.string.today_title_start)) }
                    append(" ")
                    append(stringResource(R.string.today_title_end))
                } else {
                    append(date.toDayText())
                    if (date.year != today.year) withStyle(SpanStyle(color = mutedColor)) { append(" ${date.year}") }
                }
            },
            modifier = Modifier
                .padding(vertical = 20.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun DayLinks(
    onSuggestionsClick: () -> Unit,
    onWeekClick: () -> Unit,
    onSharedListClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) =
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.SpaceBetween) {
        DayLink(stringResource(R.string.suggestions_title), onSuggestionsClick)
        DayLink(stringResource(R.string.week_title), onWeekClick)
        if (onSharedListClick != null) DayLink(stringResource(R.string.shared_title), onSharedListClick)
    }

@Composable
private fun DayLink(text: String, onClick: () -> Unit) = TextButton(onClick = onClick) {
    Text(text)
    Icon(painterResource(R.drawable.ic_next), contentDescription = null)
}

/** @param now null when the day is not today. */
@Composable
private fun DaySummary(items: List<EventItem>, next: EventItem?, now: LocalTime?, modifier: Modifier = Modifier) {
    val total = items.completableCount
    val completed = items.completedCount
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.brandColors.summaryCard,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            val smallColor = MaterialTheme.colorScheme.onSurfaceVariant
            val start = next?.startTime
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = when {
                        start == null -> stringResource(R.string.calendar_plan_count, items.size)
                        now == null -> stringResource(R.string.today_summary_first, start.toTimeText())
                        else -> stringResource(R.string.today_summary_next, start.toTimeText())
                    },
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = smallColor,
                )
                if (start != null && now != null) {
                    Text(
                        text = timeUntilText(now, start),
                        style = MaterialTheme.typography.bodyMedium,
                        color = smallColor,
                    )
                }
            }
            Text(
                text = when {
                    next != null -> next.event.title
                    total > 0 && completed == total -> stringResource(R.string.today_summary_all_done)
                    now != null -> stringResource(R.string.today_summary_nothing_scheduled)
                    total > 0 -> stringResource(R.string.day_summary_open_count, total - completed)
                    else -> items.first().event.title
                },
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (total > 0) {
                CompletionProgress(completed = completed, total = total, modifier = Modifier.padding(top = 16.dp))
                Text(
                    text = stringResource(R.string.today_summary_progress, completed, total),
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = smallColor,
                )
            }
        }
    }
}

/** Decorative: the text below it says the same thing. */
@Composable
private fun CompletionProgress(completed: Int, total: Int, modifier: Modifier = Modifier) {
    val doneColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.brandColors.track
    if (total > MAX_PROGRESS_SEGMENTS) {
        LinearProgressIndicator(
            progress = { completed.toFloat() / total },
            modifier = modifier
                .fillMaxWidth()
                .clearAndSetSemantics {},
            color = doneColor,
            trackColor = trackColor,
            drawStopIndicator = {},
        )
    } else {
        Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(total) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .background(if (index < completed) doneColor else trackColor, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun timeUntilText(now: LocalTime, start: LocalTime): String {
    val minutes = ChronoUnit.MINUTES.between(now.truncatedTo(ChronoUnit.MINUTES), start).toInt()
    return when {
        minutes < 60 -> stringResource(R.string.today_in_minutes, minutes)
        minutes % 60 == 0 -> stringResource(R.string.today_in_hours, minutes / 60)
        else -> stringResource(R.string.today_in_hours_minutes, minutes / 60, minutes % 60)
    }
}

@Composable
private fun EmptyDay(isToday: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(if (isToday) R.string.today_empty_title else R.string.calendar_empty_day),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.today_empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@PreviewLightDark
@Composable
private fun EmptyTodayPreview() {
    val today = LocalDate.of(2026, 12, 22)
    WhtTheme {
        Surface {
            TodayScreen(
                uiState = TodayUiState(today, LocalTime.NOON, days = LoadedDays(today, today, emptyMap())),
                onDateChange = {},
                onCompletedChange = { _, _ -> },
                onUpdateFailureShown = {},
                onEventClick = {},
                menuActions = EventMenuActions(),
                onWeekClick = {},
                onSuggestionsClick = {},
                onSharedListClick = {},
                onProfileClick = {},
                onSettingsClick = {},
                snackbarHostState = remember { SnackbarHostState() },
            )
        }
    }
}
