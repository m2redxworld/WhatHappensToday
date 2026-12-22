package com.m2redx.whtandroid.presentation.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.EventRow
import java.time.LocalDate

/** Keeps lines readable on tablets and in landscape. */
private val MaxContentWidth = 640.dp

@Composable
fun TodayRoute(
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TodayScreen(
        uiState = uiState,
        onCompletedChange = viewModel::setCompleted,
        onUpdateFailureShown = viewModel::onUpdateFailureShown,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

@Composable
fun TodayScreen(
    uiState: TodayUiState,
    onCompletedChange: (EventItem, Boolean) -> Unit,
    onUpdateFailureShown: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val updateFailedMessage = stringResource(R.string.today_update_failed)
    LaunchedEffect(uiState.updateFailed) {
        if (uiState.updateFailed) {
            snackbarHostState.showSnackbar(updateFailedMessage)
            onUpdateFailureShown()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        // The bottom space lets the last row scroll clear of the microphone button.
        contentPadding = PaddingValues(top = 24.dp, bottom = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Header(date = uiState.date, modifier = Modifier.contentWidth())
        }
        if (!uiState.isLoading) {
            if (uiState.items.isEmpty()) {
                item(key = "empty") { EmptyDay(modifier = Modifier.contentWidth()) }
            } else {
                item(key = "summary") {
                    DaySummary(
                        uiState = uiState,
                        modifier = Modifier
                            .contentWidth()
                            .padding(vertical = 8.dp),
                    )
                }
            }
            eventRows(uiState.items, onCompletedChange)
            if (uiState.undatedItems.isNotEmpty()) {
                item(key = "undated-title") {
                    Text(
                        text = stringResource(R.string.today_undated_title),
                        modifier = Modifier
                            .contentWidth()
                            .padding(top = 16.dp)
                            .semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                eventRows(uiState.undatedItems, onCompletedChange)
            }
        }
    }
}

private fun LazyListScope.eventRows(
    items: List<EventItem>,
    onCompletedChange: (EventItem, Boolean) -> Unit,
) {
    items(items, key = { it.key }) { item ->
        EventRow(
            item = item,
            onCompletedChange = { onCompletedChange(item, it) },
            modifier = Modifier
                .contentWidth()
                .animateItem(),
        )
    }
}

private fun Modifier.contentWidth() = widthIn(max = MaxContentWidth)
    .fillMaxWidth()
    .padding(horizontal = 20.dp)

@Composable
private fun Header(date: LocalDate?, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.app_name),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            // Keeps its line while loading so the content below does not jump.
            text = date?.toDayText().orEmpty(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DaySummary(uiState: TodayUiState, modifier: Modifier = Modifier) {
    val next = uiState.nextItem
    val total = uiState.completableCount
    val completed = uiState.completedCount
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.today_summary_plan_count, uiState.items.size),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = when {
                    next?.startTime != null ->
                        "${stringResource(R.string.today_summary_next)}: ${next.startTime.toTimeText()} ${next.event.title}"
                    total > 0 && completed == total -> stringResource(R.string.today_summary_all_done)
                    else -> stringResource(R.string.today_summary_nothing_scheduled)
                },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (total > 0) {
                LinearProgressIndicator(
                    progress = { completed.toFloat() / total },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        // The text below says the same thing.
                        .clearAndSetSemantics {},
                    trackColor = MaterialTheme.colorScheme.surface,
                    drawStopIndicator = {},
                )
                Text(
                    text = stringResource(R.string.today_summary_progress, completed, total),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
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
                snackbarHostState = remember { SnackbarHostState() },
            )
        }
    }
}
