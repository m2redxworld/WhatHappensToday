package com.m2redx.whtandroid.presentation.notice

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.presentation.eventform.scheduleText
import com.m2redx.whtandroid.presentation.eventform.toForm

/** Shows the notice above whatever bar is at the bottom of the screen. */
@Composable
fun NoticeHost(notice: Notice?, onAction: (Notice) -> Unit, onDismiss: (Notice) -> Unit, modifier: Modifier = Modifier) {
    val hostState = remember { SnackbarHostState() }
    val message = notice?.let { messageOf(it) }
    val action = when (notice) {
        is Notice.Undoable -> stringResource(R.string.notice_undo)
        is Notice.Saved if notice.canShow -> stringResource(R.string.notice_show)
        else -> null
    }
    LaunchedEffect(notice) {
        if (notice == null || message == null) return@LaunchedEffect
        val result = hostState.showSnackbar(
            message = message,
            actionLabel = action,
            duration = if (action == null) SnackbarDuration.Short else SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) onAction(notice) else onDismiss(notice)
    }
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
            .safeDrawingPadding()
            .padding(bottom = 124.dp),
    )
}

@Composable
private fun messageOf(notice: Notice): String = when (notice) {
    is Notice.Deleted -> stringResource(R.string.notice_deleted)
    is Notice.Moved -> notice.events.singleOrNull()?.let {
        stringResource(R.string.notice_moved, scheduleText(it.toForm()))
    } ?: pluralStringResource(R.plurals.notice_moved_count, notice.events.size, notice.events.size)
    Notice.Failed -> stringResource(R.string.form_failed)
    is Notice.Saved -> when {
        notice.event.startAt == null ->
            stringResource(if (notice.isNew) R.string.notice_added_undated else R.string.notice_saved_undated)
        else -> stringResource(
            if (notice.isNew) R.string.notice_added else R.string.notice_saved,
            scheduleText(notice.event.toForm()),
        )
    }
}
