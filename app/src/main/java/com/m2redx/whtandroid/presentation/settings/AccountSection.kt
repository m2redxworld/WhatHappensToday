package com.m2redx.whtandroid.presentation.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.presentation.ProfilePicture

data class AccountUiState(
    val profile: Profile? = null,
    /** False in builds that cannot sign in. */
    val canConnect: Boolean = false,
    val isConnecting: Boolean = false,
    @param:StringRes val error: Int? = null,
)

@Composable
internal fun ColumnScope.AccountSection(state: AccountUiState, onConnect: () -> Unit, onDisconnect: () -> Unit) {
    when {
        state.profile?.email != null -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProfilePicture(state.profile.photoPath)
                RowText(title = state.profile.name ?: state.profile.email, body = state.profile.email, modifier = Modifier.weight(1f))
            }
            TextButton(onClick = onDisconnect, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.settings_google_disconnect))
            }
        }
        state.canConnect -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(enabled = !state.isConnecting, role = Role.Button, onClick = onConnect)
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RowText(
                    title = stringResource(R.string.settings_google),
                    body = stringResource(R.string.settings_google_body),
                    modifier = Modifier.weight(1f),
                )
                if (state.isConnecting) CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            }
            if (state.error != null) {
                Text(
                    text = stringResource(state.error),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        else -> InfoRow(R.string.settings_google, R.string.settings_google_body, isComingSoon = true)
    }
}
