package com.m2redx.whtandroid.presentation.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import java.time.Instant
import kotlinx.coroutines.delay

class RestActions(
    val onStart: () -> Unit = {},
    val onExtend: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onSecondsChange: (Int) -> Unit = {},
)

/** Counts down the rest between two sets. It is started by hand, because only the user knows when a set is over. */
@Composable
internal fun RestBar(rest: RestUiState, actions: RestActions, modifier: Modifier = Modifier) {
    val left = secondsUntil(rest.endsAt)
    val isResting = left > 0
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = with(MaterialTheme.colorScheme) { if (isResting) primaryContainer else surfaceContainerHigh },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (isResting) {
                val description = stringResource(R.string.rest_left, durationText(left))
                Text(
                    text = "%d:%02d".format(left / 60, left % 60),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = description },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                TextButton(onClick = actions.onExtend) { Text(stringResource(R.string.rest_extend)) }
            } else {
                Text(
                    text = stringResource(R.string.rest_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                )
                LengthSelector(rest.seconds, actions.onSecondsChange)
            }
            // One button for both, so that a screen reader stays on it and tells what it does now.
            TextButton(
                onClick = if (isResting) actions.onStop else actions.onStart,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(stringResource(if (isResting) R.string.rest_stop else R.string.rest_start))
            }
        }
    }
}

@Composable
private fun LengthSelector(seconds: Int, onSelect: (Int) -> Unit) = Box {
    var isExpanded by remember { mutableStateOf(false) }
    val description = stringResource(R.string.rest_length, durationText(seconds))
    TextButton(onClick = { isExpanded = true }, modifier = Modifier.semantics { contentDescription = description }) {
        Text(durationText(seconds))
    }
    DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
        Lengths.forEach { option ->
            DropdownMenuItem(
                text = { Text(durationText(option)) },
                onClick = {
                    isExpanded = false
                    onSelect(option)
                },
            )
        }
    }
}

/** Rounded up, so that the last second is still shown as one. */
@Composable
private fun secondsUntil(at: Instant?): Int {
    fun millisLeft() = if (at == null) 0 else at.toEpochMilli() - System.currentTimeMillis()
    val seconds by produceState(((millisLeft() + 999) / 1000).toInt(), at) {
        while (true) {
            val left = millisLeft()
            value = maxOf(0, (left + 999) / 1000).toInt()
            if (left <= 0) break
            // Until the next whole second, so that it does not drift.
            delay((left - 1) % 1000 + 1)
        }
    }
    return seconds
}

private val Lengths = listOf(30, 60, 90, 120, 180, 240)

@PreviewLightDark
@Composable
private fun RestBarPreview() {
    WhtTheme { RestBar(RestUiState(seconds = 90), RestActions()) }
}
