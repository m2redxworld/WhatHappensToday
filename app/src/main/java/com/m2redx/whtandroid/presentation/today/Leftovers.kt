package com.m2redx.whtandroid.presentation.today

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.presentation.CompletionToggle
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.EventMenuActions
import com.m2redx.whtandroid.presentation.EventMenuBox
import com.m2redx.whtandroid.presentation.relativeDayText
import java.time.LocalDate

/** More than this would push today's own plans off the screen. */
private const val COLLAPSED_COUNT = 2

/** What was not done on earlier days: tick it off, or take it along to today. */
@Composable
internal fun Leftovers(
    items: List<EventItem>,
    today: LocalDate,
    onEventClick: (EventItem) -> Unit,
    onCompletedChange: (EventItem, Boolean) -> Unit,
    menuActions: EventMenuActions,
    modifier: Modifier = Modifier,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val shown = if (isExpanded) items else items.take(COLLAPSED_COUNT)
    Surface(modifier = modifier, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 6.dp)) {
            val isAllFromYesterday = items.all { it.scheduledDate == today.minusDays(1) }
            Text(
                text = stringResource(if (isAllFromYesterday) R.string.leftovers_yesterday else R.string.leftovers_earlier),
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 6.dp)
                    .semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            shown.forEach { item ->
                key(item.key) {
                    LeftoverRow(
                        item = item,
                        today = today,
                        onClick = { onEventClick(item) },
                        onCompletedChange = { onCompletedChange(item, it) },
                        menuActions = menuActions,
                    )
                }
            }
            if (items.size > 1) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (items.size > COLLAPSED_COUNT) {
                        TextButton(onClick = { isExpanded = !isExpanded }) {
                            Text(
                                if (isExpanded) {
                                    stringResource(R.string.leftovers_less)
                                } else {
                                    stringResource(R.string.leftovers_more, items.size - COLLAPSED_COUNT)
                                },
                            )
                        }
                    }
                    TextButton(onClick = { menuActions.onMove(items, today) }) {
                        Text(stringResource(R.string.leftovers_move_all))
                    }
                }
            }
        }
    }
}

@Composable
private fun LeftoverRow(
    item: EventItem,
    today: LocalDate,
    onClick: () -> Unit,
    onCompletedChange: (Boolean) -> Unit,
    menuActions: EventMenuActions,
) {
    val title = item.event.title
    val moveButton = @Composable {
        val label = stringResource(R.string.leftovers_move_label, title)
        TextButton(
            onClick = { menuActions.onMove(listOf(item), today) },
            modifier = Modifier.semantics { contentDescription = label },
        ) {
            Text(stringResource(R.string.event_move_today))
        }
    }
    // With large letters there is no room left for the title next to it.
    val isButtonBelow = LocalDensity.current.fontScale > 1.3f
    Row(verticalAlignment = Alignment.CenterVertically) {
        CompletionToggle(title = title, isCompleted = item.isCompleted, onChange = onCompletedChange)
        Column(modifier = Modifier.weight(1f)) {
            EventMenuBox(item, today, menuActions) { openMenu ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .combinedClickable(
                            onLongClickLabel = stringResource(R.string.event_menu),
                            onLongClick = openMenu,
                            onClick = onClick,
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(
                            item.scheduledDate?.let { relativeDayText(it, today) },
                            item.startTime?.takeUnless { item.event.isAllDay }?.toTimeText(),
                        ).joinToString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (isButtonBelow) moveButton()
        }
        if (!isButtonBelow) moveButton()
    }
}
