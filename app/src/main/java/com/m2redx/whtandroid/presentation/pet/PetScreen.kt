package com.m2redx.whtandroid.presentation.pet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.Pet
import com.m2redx.whtandroid.domain.model.PetCare
import com.m2redx.whtandroid.domain.model.PetKind
import com.m2redx.whtandroid.presentation.DetailHeader
import com.m2redx.whtandroid.presentation.navigation.PetRoute
import com.m2redx.whtandroid.presentation.relativeDayText
import java.time.LocalDate

/** @param onAddCare gets the title to suggest. */
@Composable
fun PetRoute(
    route: PetRoute,
    onBack: () -> Unit,
    onAddCare: (PetCare, title: String) -> Unit,
    onCareClick: (Event) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PetViewModel = hiltViewModel<PetViewModel, PetViewModel.Factory> { it.create(route) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    uiState?.let { state ->
        LaunchedEffect(state.pet == null) {
            if (state.pet == null) onBack()
        }
        PetScreen(
            uiState = state,
            actions = PetActions(
                onSave = viewModel::save,
                onRemove = viewModel::remove,
                onDoneChange = viewModel::setDone,
                onAddCare = onAddCare,
                onCareClick = onCareClick,
                onFailureShown = viewModel::onFailureShown,
                onBack = onBack,
            ),
            modifier = modifier,
        )
    }
}

class PetActions(
    val onSave: (String, PetKind) -> Unit = { _, _ -> },
    val onRemove: () -> Unit = {},
    val onDoneChange: (EventOccurrence, Boolean) -> Unit = { _, _ -> },
    val onAddCare: (PetCare, String) -> Unit = { _, _ -> },
    val onCareClick: (Event) -> Unit = {},
    val onFailureShown: () -> Unit = {},
    val onBack: () -> Unit = {},
)

@Composable
internal fun PetScreen(uiState: PetUiState, actions: PetActions, modifier: Modifier = Modifier) {
    val pet = uiState.pet ?: return
    var isEditing by rememberSaveable { mutableStateOf(false) }
    var isConfirmingRemoval by rememberSaveable { mutableStateOf(false) }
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
        topBar = {
            DetailHeader(
                title = pet.name,
                details = listOf("${pet.kind.symbol} ${stringResource(pet.kind.label)}"),
                onBack = actions.onBack,
                onEdit = { isEditing = true },
            )
        },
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
                CardSection(title = stringResource(R.string.pet_cares)) {
                    if (uiState.cares.isEmpty()) {
                        Text(
                            text = stringResource(R.string.pet_no_cares),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    uiState.cares.forEach { CareRow(it, uiState.today, actions) }
                }
                CardSection(title = stringResource(R.string.pet_add_care)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pet.kind.cares.forEach { care ->
                            val label = stringResource(care.label)
                            val title = stringResource(R.string.pet_care_title, label, pet.name)
                            AssistChip(onClick = { actions.onAddCare(care, title) }, label = { Text(label) })
                        }
                    }
                    Text(
                        text = stringResource(R.string.pet_add_care_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { isConfirmingRemoval = true }, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.pet_remove), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (isEditing) {
        PetDialog(
            pet = pet,
            onSave = { name, kind ->
                isEditing = false
                actions.onSave(name, kind)
            },
            onDismiss = { isEditing = false },
        )
    }
    if (isConfirmingRemoval) {
        AlertDialog(
            onDismissRequest = { isConfirmingRemoval = false },
            title = { Text(stringResource(R.string.pet_remove_title, pet.name)) },
            text = { Text(stringResource(R.string.pet_remove_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        isConfirmingRemoval = false
                        actions.onRemove()
                    },
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { isConfirmingRemoval = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun CareRow(care: CareItem, today: LocalDate, actions: PetActions) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.small)
                .clickable(
                    onClickLabel = stringResource(R.string.action_edit),
                    role = Role.Button,
                    onClick = { actions.onCareClick(care.event) },
                )
                .heightIn(min = 48.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(text = care.event.title, style = MaterialTheme.typography.titleMedium)
            val lastDone = care.lastDone?.let {
                stringResource(R.string.pet_last_done, relativeDayText(it, today))
            }
            Text(
                text = listOfNotNull(scheduleText(care.event), lastDone).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        care.today?.let { occurrence ->
            val description = stringResource(R.string.pet_done_today, care.event.title)
            Checkbox(
                checked = occurrence.isCompleted,
                onCheckedChange = { actions.onDoneChange(occurrence, it) },
                modifier = Modifier.semantics { contentDescription = description },
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PetPreview() {
    WhtTheme {
        PetScreen(
            uiState = PetUiState(Pet("p", "Pamuk", PetKind.CAT), today = LocalDate.of(2026, 12, 24)),
            actions = PetActions(),
        )
    }
}
