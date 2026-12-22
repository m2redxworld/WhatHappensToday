package com.m2redx.whtandroid.presentation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.EventType

@Composable
fun EventRow(
    item: EventItem,
    onCompletedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val event = item.event
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 72.dp)
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (item.isCompleted) mutedColor else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else null,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                event.description?.let { description ->
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = mutedColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(event.type.icon),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    val type = stringResource(event.type.label)
                    val time = item.timeText()
                    Text(
                        text = if (time == null) type else "$time · $type",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mutedColor,
                    )
                }
            }
            if (event.type.isCompletable) {
                val label = stringResource(R.string.event_completed_label, event.title)
                Checkbox(
                    checked = item.isCompleted,
                    onCheckedChange = onCompletedChange,
                    modifier = Modifier.semantics { contentDescription = label },
                )
            }
        }
    }
}

@Composable
private fun EventItem.timeText(): String? = when {
    event.isAllDay -> stringResource(R.string.event_all_day)
    startTime == null -> null
    endTime == null -> startTime.toTimeText()
    else -> stringResource(R.string.event_time_range, startTime.toTimeText(), endTime.toTimeText())
}

@get:StringRes
private val EventType.label: Int
    get() = when (this) {
        EventType.EVENT -> R.string.event_type_event
        EventType.TASK -> R.string.event_type_task
        EventType.ROUTINE -> R.string.event_type_routine
        EventType.REMINDER -> R.string.event_type_reminder
    }

@get:DrawableRes
private val EventType.icon: Int
    get() = when (this) {
        EventType.EVENT -> R.drawable.ic_event
        EventType.TASK -> R.drawable.ic_task
        EventType.ROUTINE -> R.drawable.ic_routine
        EventType.REMINDER -> R.drawable.ic_reminder
    }
