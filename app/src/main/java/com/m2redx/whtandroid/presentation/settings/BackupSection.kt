package com.m2redx.whtandroid.presentation.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.time.toFullDateText
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.repository.BackupSummary
import com.m2redx.whtandroid.presentation.eventform.ConfirmDialog
import java.time.ZoneId

/** Lets the user pick where the file goes, so no access to other files is needed. */
@Composable
internal fun BackupRoute(viewModel: BackupViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val saveRequest = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_TYPE)) { uri ->
        if (uri != null) viewModel.save(uri.toString())
    }
    val openRequest = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.open(uri.toString())
    }
    BackupSection(
        uiState = uiState,
        onSaveClick = { saveRequest.launch(viewModel.fileName()) },
        // Some places give the file another type, so any file can be picked. Its content decides.
        onOpenClick = { openRequest.launch(arrayOf("*/*")) },
        onRestore = viewModel::restore,
        onDismiss = viewModel::dismiss,
    )
}

/** Keeps places for files from changing the end of the name. */
private const val BACKUP_TYPE = "application/octet-stream"

@Composable
internal fun BackupSection(
    uiState: BackupUiState,
    onSaveClick: () -> Unit,
    onOpenClick: () -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CardSection(title = stringResource(R.string.backup_title), modifier = modifier) {
        Text(
            text = stringResource(R.string.backup_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onSaveClick, enabled = !uiState.isWorking) {
                Text(stringResource(R.string.backup_save))
            }
            TextButton(onClick = onOpenClick, enabled = !uiState.isWorking) {
                Text(stringResource(R.string.backup_open))
            }
        }
        val message = if (uiState.isWorking) R.string.backup_working else uiState.message
        if (message != null) {
            Text(
                text = stringResource(message),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
                color = if (uiState.hasFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
    }
    uiState.found?.let {
        ConfirmDialog(
            title = stringResource(R.string.backup_restore_title),
            text = it.summary.toText() + "\n\n" + stringResource(R.string.backup_restore_warning),
            confirm = stringResource(R.string.backup_open),
            dismiss = stringResource(R.string.action_cancel),
            onConfirm = onRestore,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun BackupSummary.toText(): String {
    val resources = LocalResources.current
    val made = createdAt.atZone(ZoneId.systemDefault())
    val counts = listOf(
        R.plurals.backup_events to events,
        R.plurals.backup_sets to workoutSets,
        R.plurals.backup_foods to foods,
        R.plurals.backup_weights to weights,
        R.plurals.backup_pets to pets,
        R.plurals.backup_periods to periods,
    ).filter { (_, count) -> count > 0 }
        .joinToString { (text, count) -> resources.getQuantityString(text, count, count) }
    return stringResource(
        R.string.backup_summary,
        made.toLocalDate().toFullDateText(),
        made.toLocalTime().toTimeText(),
        counts.ifEmpty { stringResource(R.string.backup_empty) },
    )
}
