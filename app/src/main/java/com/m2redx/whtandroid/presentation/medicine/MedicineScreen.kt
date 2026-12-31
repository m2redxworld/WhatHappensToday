package com.m2redx.whtandroid.presentation.medicine

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.Medicine
import com.m2redx.whtandroid.presentation.DetailHeader
import com.m2redx.whtandroid.presentation.eventform.ConfirmDialog
import com.m2redx.whtandroid.core.text.halvesText
import java.time.LocalTime

@Composable
fun MedicineRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: MedicineViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    uiState?.let {
        MedicineScreen(
            uiState = it,
            onSave = viewModel::save,
            onAddStock = viewModel::addStock,
            onRemove = viewModel::remove,
            onFailureShown = viewModel::onFailureShown,
            onBack = onBack,
            modifier = modifier,
        )
    }
}

/** @param onSave gets the ID of the medicine, or null for a new one. */
@Composable
internal fun MedicineScreen(
    uiState: MedicineUiState,
    onSave: (String?, MedicineInput) -> Unit,
    onAddStock: (String, Int) -> Unit,
    onRemove: (String) -> Unit,
    onFailureShown: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isAdding by rememberSaveable { mutableStateOf(false) }
    var editedId by rememberSaveable { mutableStateOf<String?>(null) }
    var refilledId by rememberSaveable { mutableStateOf<String?>(null) }
    var removedId by rememberSaveable { mutableStateOf<String?>(null) }
    fun find(id: String?) = uiState.medicines.find { it.id == id }
    val snackbarHostState = remember { SnackbarHostState() }
    val failedMessage = stringResource(R.string.form_failed)
    LaunchedEffect(uiState.hasFailed) {
        if (uiState.hasFailed) {
            snackbarHostState.showSnackbar(failedMessage)
            onFailureShown()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
        topBar = { DetailHeader(stringResource(R.string.medicine_title), details = emptyList(), onBack) },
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
                CardSection(title = stringResource(R.string.medicine_yours)) {
                    if (uiState.medicines.isEmpty()) {
                        Text(
                            text = stringResource(R.string.medicine_none),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    uiState.medicines.forEachIndexed { index, medicine ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        MedicineRow(
                            medicine = medicine,
                            onClick = { editedId = medicine.id },
                            onRefillClick = { refilledId = medicine.id },
                        )
                    }
                    TextButton(onClick = { isAdding = true }, modifier = Modifier.align(Alignment.End)) {
                        Text(stringResource(R.string.medicine_add))
                    }
                }
                Text(
                    text = stringResource(R.string.medicine_disclaimer),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (isAdding) {
        MedicineDialog(
            medicine = null,
            onSave = {
                isAdding = false
                onSave(null, it)
            },
            onDismiss = { isAdding = false },
        )
    }
    find(editedId)?.let { medicine ->
        MedicineDialog(
            medicine = medicine,
            onSave = {
                editedId = null
                onSave(medicine.id, it)
            },
            onDismiss = { editedId = null },
            onRemove = {
                editedId = null
                removedId = medicine.id
            },
        )
    }
    find(refilledId)?.let { medicine ->
        RefillDialog(
            medicine = medicine,
            onAdd = {
                refilledId = null
                onAddStock(medicine.id, it)
            },
            onDismiss = { refilledId = null },
        )
    }
    find(removedId)?.let { medicine ->
        ConfirmDialog(
            title = stringResource(R.string.pet_remove_title, medicine.name),
            text = stringResource(R.string.medicine_remove_body),
            confirm = stringResource(R.string.action_delete),
            dismiss = stringResource(R.string.action_cancel),
            onConfirm = {
                removedId = null
                onRemove(medicine.id)
            },
            onDismiss = { removedId = null },
        )
    }
}

@Composable
private fun MedicineRow(medicine: Medicine, onClick: () -> Unit, onRefillClick: () -> Unit) = Column {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = stringResource(R.string.action_edit), role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Text(text = medicine.name, style = MaterialTheme.typography.titleMedium)
        Text(
            text = listOf(
                if (medicine.times.isEmpty()) {
                    stringResource(R.string.medicine_no_times)
                } else {
                    medicine.times.joinToString { it.toTimeText() }
                },
                stringResource(R.string.medicine_pieces, halvesText(medicine.halvesPerDose)),
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        medicine.remainingHalves?.let { remaining ->
            Text(
                text = listOfNotNull(
                    stringResource(R.string.medicine_remaining, halvesText(remaining)),
                    daysLeftText(medicine).ifEmpty { null },
                    if (medicine.isRunningLow) stringResource(R.string.medicine_running_low) else null,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = with(MaterialTheme.colorScheme) { if (medicine.isRunningLow) error else onSurfaceVariant },
            )
        }
    }
    if (medicine.remainingHalves != null) {
        val description = stringResource(R.string.medicine_refill_of, medicine.name)
        TextButton(
            onClick = onRefillClick,
            modifier = Modifier
                .align(Alignment.End)
                .semantics { contentDescription = description },
        ) {
            Text(stringResource(R.string.medicine_refill))
        }
    }
}

@PreviewLightDark
@Composable
private fun MedicinePreview() {
    val times = listOf(LocalTime.of(8, 0), LocalTime.of(20, 0))
    WhtTheme {
        MedicineScreen(
            uiState = MedicineUiState(
                listOf(
                    Medicine("a", "Magnezyum", halvesPerDose = 2, remainingHalves = 16, times = times),
                    Medicine("b", "D vitamini", halvesPerDose = 1, remainingHalves = null, times = times.take(1)),
                ),
            ),
            onSave = { _, _ -> },
            onAddStock = { _, _ -> },
            onRemove = {},
            onFailureShown = {},
            onBack = {},
        )
    }
}
