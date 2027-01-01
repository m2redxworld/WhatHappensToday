package com.m2redx.whtandroid.presentation.settings

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.presentation.eventform.ConfirmDialog

@Composable
internal fun EraseRoute(viewModel: EraseViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    EraseSection(uiState = uiState, onErase = viewModel::erase)
}

@Composable
internal fun EraseSection(uiState: EraseUiState, onErase: () -> Unit, modifier: Modifier = Modifier) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    CardSection(title = stringResource(R.string.erase_title), modifier = modifier) {
        Text(
            text = stringResource(R.string.erase_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
            onClick = { isAsking = true },
            enabled = !uiState.isWorking,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
            Text(stringResource(R.string.erase_action))
        }
        if (uiState.isWorking || uiState.hasFailed) {
            Text(
                text = stringResource(
                    when {
                        uiState.isWorking -> R.string.backup_working
                        uiState.needsConnection -> R.string.erase_needs_connection
                        else -> R.string.erase_failed
                    },
                ),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
                color = if (uiState.hasFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
    }
    if (isAsking) {
        ConfirmDialog(
            title = stringResource(R.string.erase_confirm_title),
            text = stringResource(R.string.erase_confirm_body),
            confirm = stringResource(R.string.erase_confirm),
            dismiss = stringResource(R.string.action_cancel),
            onConfirm = {
                isAsking = false
                onErase()
            },
            onDismiss = { isAsking = false },
        )
    }
}
