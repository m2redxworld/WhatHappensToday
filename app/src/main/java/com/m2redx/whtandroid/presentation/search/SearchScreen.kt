package com.m2redx.whtandroid.presentation.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.Placeholder
import com.m2redx.whtandroid.core.designsystem.component.fieldName
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toFullDateText
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.search.SearchResult
import com.m2redx.whtandroid.domain.search.SearchResults
import com.m2redx.whtandroid.presentation.DetailHeader
import com.m2redx.whtandroid.presentation.eventform.repeatText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun SearchRoute(
    onBack: () -> Unit,
    onResultClick: (SearchResult) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SearchScreen(uiState, onQueryChange = viewModel::search, onResultClick, onBack, modifier)
}

@Composable
internal fun SearchScreen(
    uiState: SearchUiState?,
    onQueryChange: (String) -> Unit,
    onResultClick: (SearchResult) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(query) { onQueryChange(query) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    // Only when it opens: coming back from a result, the keyboard would cover the others.
    var hasStarted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!hasStarted) focusRequester.requestFocus()
        hasStarted = true
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
        topBar = { DetailHeader(title = stringResource(R.string.search_title), details = emptyList(), onBack = onBack) },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        val contentWidth = Modifier
            .widthIn(max = MaxContentWidth)
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(MAX_LENGTH) },
                modifier = contentWidth
                    .focusRequester(focusRequester)
                    .fieldName(stringResource(R.string.search_open)),
                placeholder = { Placeholder(stringResource(R.string.search_open)) },
                trailingIcon = if (query.isEmpty()) {
                    null
                } else {
                    {
                        IconButton(
                            onClick = {
                                query = ""
                                focusRequester.requestFocus()
                            },
                        ) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.search_clear)) }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
            )
            if (uiState != null) Results(uiState, onResultClick, contentWidth)
        }
    }
}

/** @param modifier for each of the rows, because the list itself scrolls across the whole width. */
@Composable
private fun Results(uiState: SearchUiState, onResultClick: (SearchResult) -> Unit, modifier: Modifier = Modifier) {
    val (query, today, results) = uiState
    if (results.isEmpty) {
        Text(
            text = if (query.isEmpty()) stringResource(R.string.search_hint) else stringResource(R.string.search_nothing, query),
            modifier = modifier
                .padding(top = 18.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        group(R.string.search_upcoming, results.upcoming, today, onResultClick, modifier)
        group(R.string.search_past, results.past, today, onResultClick, modifier)
    }
}

private fun LazyListScope.group(
    title: Int,
    results: List<SearchResult>,
    today: LocalDate,
    onResultClick: (SearchResult) -> Unit,
    modifier: Modifier,
) {
    if (results.isEmpty()) return
    item(key = title) {
        Text(
            text = stringResource(title),
            modifier = modifier
                .padding(top = 18.dp, bottom = 4.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    items(results, key = { it.key }) { ResultRow(it, today, onClick = { onResultClick(it) }, modifier) }
}

@Composable
private fun ResultRow(result: SearchResult, today: LocalDate, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
    ) {
        Text(text = result.event.title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = timeText(result, today),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val details = result.contents.joinToString().ifEmpty { result.event.description.orEmpty() }
        if (details.isNotEmpty()) {
            Text(
                text = details,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Such as "Her Pazartesi · 18:00" or "3 Mayıs Pazartesi · Tamamlandı". */
@Composable
private fun timeText(result: SearchResult, today: LocalDate): String {
    val event = result.event
    val date = result.date ?: return stringResource(R.string.form_undated)
    val rule = event.recurrence
    val day = when {
        result.isSeries && rule != null -> repeatText(rule)
        date.year == today.year -> date.toDayText()
        else -> date.toFullDateText()
    }
    val time = event.startAt?.takeUnless { event.isAllDay }
        ?.let { Instant.ofEpochMilli(it).atZone(ZoneId.of(event.timezone)).toLocalTime().toTimeText() }
    val done = if (rule == null && event.isCompleted) stringResource(R.string.reminder_done) else null
    return listOfNotNull(day, time, done).joinToString(" · ")
}

private val MaxContentWidth = 640.dp
private const val MAX_LENGTH = 100

@PreviewLightDark
@Composable
private fun SearchPreview() {
    WhtTheme {
        SearchScreen(
            uiState = SearchUiState("", LocalDate.of(2026, 12, 27), SearchResults(emptyList(), emptyList())),
            onQueryChange = {},
            onResultClick = {},
            onBack = {},
        )
    }
}
