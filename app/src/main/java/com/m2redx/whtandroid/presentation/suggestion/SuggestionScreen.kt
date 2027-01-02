package com.m2redx.whtandroid.presentation.suggestion

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.saidElsewhere
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.DayRhythm
import com.m2redx.whtandroid.domain.suggestion.Suggestion
import com.m2redx.whtandroid.domain.suggestion.SuggestionReason
import com.m2redx.whtandroid.domain.suggestion.SuggestionSource
import com.m2redx.whtandroid.domain.suggestion.suggest
import com.m2redx.whtandroid.presentation.DetailHeader
import com.m2redx.whtandroid.presentation.mustAskToNotify
import com.m2redx.whtandroid.presentation.pet.recurrenceText
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun SuggestionRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: SuggestionViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var waiting by remember { mutableStateOf<Suggestion?>(null) }
    // The answer only decides whether the reminders will be shown; they are added either way.
    val notificationRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        waiting?.let(viewModel::accept)
        waiting = null
    }
    uiState?.let { state ->
        SuggestionScreen(
            uiState = state,
            actions = SuggestionActions(
                onRhythmChange = viewModel::setRhythm,
                onAccept = {
                    if (context.mustAskToNotify()) {
                        waiting = it
                        notificationRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.accept(it)
                    }
                },
                onDismiss = viewModel::dismiss,
                onRestore = viewModel::restoreDismissed,
                onFailureShown = viewModel::onFailureShown,
                onBack = onBack,
            ),
            modifier = modifier,
        )
    }
}

class SuggestionActions(
    val onRhythmChange: (DayRhythm) -> Unit = {},
    val onAccept: (Suggestion) -> Unit = {},
    val onDismiss: (Suggestion) -> Unit = {},
    val onRestore: () -> Unit = {},
    val onFailureShown: () -> Unit = {},
    val onBack: () -> Unit = {},
)

@Composable
internal fun SuggestionScreen(uiState: SuggestionUiState, actions: SuggestionActions, modifier: Modifier = Modifier) {
    val snackbarHostState = remember { SnackbarHostState() }
    val failedMessage = stringResource(R.string.form_failed)
    LaunchedEffect(uiState.hasFailed) {
        if (uiState.hasFailed) {
            snackbarHostState.showSnackbar(failedMessage)
            actions.onFailureShown()
        }
    }
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
        topBar = { DetailHeader(stringResource(R.string.suggestions_title), details = emptyList(), actions.onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                CardSection(title = stringResource(R.string.suggestions_for_you)) {
                    if (uiState.suggestions.isEmpty()) Note(stringResource(R.string.suggestions_none))
                    uiState.suggestions.forEachIndexed { index, suggestion ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SuggestionItem(suggestion, actions)
                    }
                    if (uiState.hasDismissed) {
                        TextButton(onClick = actions.onRestore, modifier = Modifier.align(Alignment.End)) {
                            Text(stringResource(R.string.suggestions_restore))
                        }
                    }
                }
                RhythmCard(uiState.rhythm, actions.onRhythmChange)
                Note(stringResource(R.string.suggestions_privacy))
            }
        }
    }
}

@Composable
private fun SuggestionItem(suggestion: Suggestion, actions: SuggestionActions) {
    Column {
        Text(text = suggestion.title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = suggestion.plans.groupBy { it.recurrence }.map { (rule, plans) ->
                "${recurrenceText(rule)}, ${plans.joinToString { it.time.toTimeText() }}"
            }.joinToString("\n"),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Note(stringResource(suggestion.reason.text))
        Row(modifier = Modifier.align(Alignment.End)) {
            val dismissLabel = stringResource(R.string.suggestion_dismiss_label, suggestion.title)
            val acceptLabel = stringResource(R.string.suggestion_accept_label, suggestion.title)
            TextButton(
                onClick = { actions.onDismiss(suggestion) },
                modifier = Modifier.semantics { contentDescription = dismissLabel },
            ) {
                Text(stringResource(R.string.suggestion_dismiss), modifier = Modifier.saidElsewhere())
            }
            TextButton(
                onClick = { actions.onAccept(suggestion) },
                modifier = Modifier.semantics { contentDescription = acceptLabel },
            ) {
                Text(stringResource(R.string.suggestion_accept), modifier = Modifier.saidElsewhere())
            }
        }
    }
}

private val SuggestionReason.text: Int
    get() = when (this) {
        SuggestionReason.HABIT -> R.string.suggestion_habit
        SuggestionReason.SLEEP -> R.string.suggestion_sleep
        SuggestionReason.MORNING -> R.string.suggestion_morning
        SuggestionReason.MEALS -> R.string.suggestion_meals
        SuggestionReason.WATER -> R.string.suggestion_water
        SuggestionReason.MEDICINE -> R.string.suggestion_medicine
        SuggestionReason.WEIGHT -> R.string.suggestion_weight
        SuggestionReason.WALK -> R.string.suggestion_walk
        SuggestionReason.WORKOUT -> R.string.suggestion_workout
        SuggestionReason.PET -> R.string.suggestion_pet
    }

@Composable
private fun Note(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@PreviewLightDark
@Composable
private fun SuggestionPreview() {
    val rhythm = DayRhythm(wakeUp = LocalTime.of(7, 30), waterGlasses = 8)
    WhtTheme {
        SuggestionScreen(
            uiState = SuggestionUiState(rhythm, SuggestionSource(LocalDate.of(2026, 12, 24), rhythm = rhythm).suggest()),
            actions = SuggestionActions(),
        )
    }
}
