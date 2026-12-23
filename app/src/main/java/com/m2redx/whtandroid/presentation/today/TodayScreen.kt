package com.m2redx.whtandroid.presentation.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.eventTimeline
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** Keeps lines readable on tablets and in landscape. */
private val MaxContentWidth = 640.dp

/** Above this, separate progress segments become too thin to read. */
private const val MAX_PROGRESS_SEGMENTS = 10

@Composable
fun TodayRoute(
    onEventClick: (EventItem) -> Unit,
    onSettingsClick: () -> Unit,
    snackbarHostState: SnackbarHostState,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TodayScreen(
        uiState = uiState,
        onCompletedChange = viewModel::setCompleted,
        onUpdateFailureShown = viewModel::onUpdateFailureShown,
        onEventClick = onEventClick,
        onSettingsClick = onSettingsClick,
        snackbarHostState = snackbarHostState,
        bottomPadding = bottomPadding,
        modifier = modifier,
    )
}

/** @param bottomPadding height of whatever floats over the end of the list. */
@Composable
fun TodayScreen(
    uiState: TodayUiState,
    onCompletedChange: (EventItem, Boolean) -> Unit,
    onUpdateFailureShown: () -> Unit,
    onEventClick: (EventItem) -> Unit,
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

    val contentWidth = Modifier
        .widthIn(max = MaxContentWidth)
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding + 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "header") {
            Header(date = uiState.date, onSettingsClick = onSettingsClick, modifier = contentWidth)
        }
        if (!uiState.isLoading) {
            if (uiState.items.isEmpty()) {
                item(key = "empty") { EmptyDay(modifier = contentWidth) }
            } else {
                item(key = "summary") {
                    DaySummary(uiState = uiState, modifier = contentWidth.padding(bottom = 26.dp))
                }
                eventTimeline(uiState.items, uiState.now, onEventClick, onCompletedChange, contentWidth)
            }
            if (uiState.undatedItems.isNotEmpty()) {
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
                eventTimeline(uiState.undatedItems, now = null, onEventClick, onCompletedChange, contentWidth)
            }
        }
    }
}

@Composable
private fun Header(date: LocalDate?, onSettingsClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfilePicture()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    // Keeps its line while loading so the content below does not jump.
                    text = date?.toDayText().orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.today_greeting),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            RoundIconButton(R.drawable.ic_settings, stringResource(R.string.nav_settings), onSettingsClick)
        }
        val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = mutedColor)) { append(stringResource(R.string.today_title_start)) }
                append(" ")
                append(stringResource(R.string.today_title_end))
            },
            modifier = Modifier
                .padding(vertical = 20.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

/** A neutral figure until there is an account to take a photo from. */
@Composable
private fun ProfilePicture() {
    Box(
        modifier = Modifier
            .size(48.dp)
            .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_person),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun DaySummary(uiState: TodayUiState, modifier: Modifier = Modifier) {
    val next = uiState.nextItem
    val total = uiState.completableCount
    val completed = uiState.completedCount
    val planCount = stringResource(R.string.today_summary_plan_count, uiState.items.size)
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.brandColors.summaryCard,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            val smallColor = MaterialTheme.colorScheme.onSurfaceVariant
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = next?.startTime?.let { stringResource(R.string.today_summary_next, it.toTimeText()) }
                        ?: planCount,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = smallColor,
                )
                if (next?.startTime != null && uiState.now != null) {
                    Text(
                        text = timeUntilText(uiState.now, next.startTime),
                        style = MaterialTheme.typography.bodyMedium,
                        color = smallColor,
                    )
                }
            }
            Text(
                text = when {
                    next != null -> next.event.title
                    total > 0 && completed == total -> stringResource(R.string.today_summary_all_done)
                    else -> stringResource(R.string.today_summary_nothing_scheduled)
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
private fun EmptyDay(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.today_empty_title),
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
    WhtTheme {
        Surface {
            TodayScreen(
                uiState = TodayUiState(isLoading = false, date = LocalDate.of(2026, 12, 22)),
                onCompletedChange = { _, _ -> },
                onUpdateFailureShown = {},
                onEventClick = {},
                onSettingsClick = {},
                snackbarHostState = remember { SnackbarHostState() },
            )
        }
    }
}
