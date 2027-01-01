package com.m2redx.whtandroid.presentation.sharedlist

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.domain.model.ListInvite
import com.m2redx.whtandroid.domain.model.ListMember
import com.m2redx.whtandroid.domain.model.SharedListState
import com.m2redx.whtandroid.domain.shopping.InviteCode
import com.m2redx.whtandroid.presentation.eventform.ConfirmDialog

@Composable
internal fun StartOrJoin(
    initialName: String,
    wasRemoved: Boolean,
    isWorking: Boolean,
    onCreate: (String) -> Unit,
    onJoin: (code: String, name: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var code by rememberSaveable { mutableStateOf("") }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(22.dp)) {
        if (wasRemoved) {
            Text(
                text = stringResource(R.string.shared_was_removed),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Note(stringResource(R.string.shared_explained))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.shared_field_name)) },
            supportingText = { Text(stringResource(R.string.shared_name_hint)) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
        )
        CardSection(title = stringResource(R.string.shared_join_title)) {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.shared_field_code)) },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
            )
            Button(
                onClick = { onJoin(code, name) },
                enabled = !isWorking && name.isNotBlank() && code.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.shared_join)) }
        }
        CardSection(title = stringResource(R.string.shared_create_title)) {
            Note(stringResource(R.string.shared_create_body))
            FilledTonalButton(
                onClick = { onCreate(name) },
                enabled = !isWorking && name.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.shared_create)) }
        }
        if (isWorking) Working()
        Note(stringResource(R.string.shared_privacy))
    }
}

/** @param problem what just went wrong. */
@Composable
internal fun PeopleDialog(
    list: SharedListState.Joined,
    invite: ListInvite?,
    isWorking: Boolean,
    problem: String?,
    actions: SharedListActions,
    onDismiss: () -> Unit,
) {
    var isLeaving by rememberSaveable { mutableStateOf(false) }
    var removedId by rememberSaveable { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shared_people)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                list.members.forEach { member ->
                    MemberRow(member, onRemove = if (list.isOwner && !member.isMe) ({ removedId = member.id }) else null)
                }
                if (invite == null) {
                    FilledTonalButton(onClick = actions.onInvite, enabled = !isWorking, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.shared_invite))
                    }
                } else {
                    Invite(invite)
                }
                if (isWorking) Working()
                if (problem != null) {
                    Text(
                        text = problem,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) } },
        dismissButton = {
            TextButton(onClick = { isLeaving = true }, enabled = !isWorking) {
                Text(stringResource(R.string.shared_leave), color = MaterialTheme.colorScheme.error)
            }
        },
    )
    if (isLeaving) {
        ConfirmDialog(
            title = stringResource(R.string.shared_leave_title),
            text = stringResource(if (list.members.size > 1) R.string.shared_leave_body else R.string.shared_leave_last_body),
            confirm = stringResource(R.string.shared_leave_confirm),
            dismiss = stringResource(R.string.action_cancel),
            onConfirm = {
                isLeaving = false
                actions.onLeave()
            },
            onDismiss = { isLeaving = false },
        )
    }
    list.members.find { it.id == removedId }?.let { member ->
        ConfirmDialog(
            title = stringResource(R.string.shared_remove_member_title, member.name),
            text = stringResource(R.string.shared_remove_member_body),
            confirm = stringResource(R.string.shared_remove_member_confirm),
            dismiss = stringResource(R.string.action_cancel),
            onConfirm = {
                removedId = null
                actions.onMemberRemove(member)
            },
            onDismiss = { removedId = null },
        )
    }
}

@Composable
private fun MemberRow(member: ListMember, onRemove: (() -> Unit)?) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(
        text = if (member.isMe) stringResource(R.string.shared_me, member.name) else member.name,
        modifier = Modifier.weight(1f),
        style = MaterialTheme.typography.titleMedium,
    )
    if (onRemove != null) {
        IconButton(onClick = onRemove) {
            Icon(painterResource(R.drawable.ic_close), stringResource(R.string.shared_remove_member, member.name))
        }
    }
}

@Composable
private fun Invite(invite: ListInvite) {
    val context = LocalContext.current
    val code = InviteCode.format(invite.code)
    val message = stringResource(R.string.shared_invite_message, code)
    // Letter by letter, because it is not a word.
    val spelled = stringResource(R.string.shared_invite_spelled, invite.code.toList().joinToString(" "))
    Text(
        text = code,
        modifier = Modifier.semantics {
            contentDescription = spelled
            liveRegion = LiveRegionMode.Polite
        },
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.primary,
    )
    Note(stringResource(R.string.shared_invite_explained))
    FilledTonalButton(onClick = { context.share(message) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.shared_invite_send))
    }
}

@Composable
private fun Working() = Text(
    text = stringResource(R.string.shared_working),
    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.primary,
)

@Composable
private fun Note(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

private fun Context.share(text: String) {
    val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    try {
        startActivity(Intent.createChooser(intent, null))
    } catch (e: ActivityNotFoundException) {
        // The code is on screen, so it can still be passed on.
        Log.w("SharedListPeople", "Nothing to share with", e)
    }
}
