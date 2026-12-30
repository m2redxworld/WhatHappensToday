package com.m2redx.whtandroid.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.saidElsewhere
import com.m2redx.whtandroid.core.designsystem.theme.brandColors
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.Medicine
import com.m2redx.whtandroid.domain.model.RecurrenceRule
import com.m2redx.whtandroid.core.text.halvesText
import com.m2redx.whtandroid.presentation.medicine.daysLeftText
import java.time.LocalDate
import java.time.LocalTime

private val NodeWidth = 12.dp
private val NodeCenterY = 12.dp
private val ColumnGap = 14.dp

/**
 * Events along a vertical line, in the order given.
 *
 * @param now draws a marker between past and upcoming events; null when the list is not about today.
 * @param rowModifier applied to every row, for example to set its width.
 */
fun LazyListScope.eventTimeline(
    items: List<EventItem>,
    now: LocalTime?,
    today: LocalDate,
    onEventClick: (EventItem) -> Unit,
    menuActions: EventMenuActions,
    onCompletedChange: (EventItem, Boolean) -> Unit,
    rowModifier: Modifier = Modifier,
) {
    val startedCount = items.startedCount(now)

    fun rows(range: IntRange) = itemsIndexed(items.slice(range), key = { _, item -> item.key }) { offset, item ->
        val index = range.first + offset
        TimelineRow(
            item = item,
            // The marker interrupts the line, so it starts again below it.
            isFirst = index == 0 || (now != null && index == startedCount),
            isLast = index == items.lastIndex,
            today = today,
            menuActions = menuActions,
            onClick = { onEventClick(item) },
            onCompletedChange = { onCompletedChange(item, it) },
            modifier = rowModifier.animateItem(),
        )
    }

    rows(0 until startedCount)
    if (now != null) {
        item(key = "now") { NowMarker(now, rowModifier.animateItem()) }
        rows(startedCount until items.size)
    }
}

/** The same as [eventTimeline], for a few events inside something that scrolls as a whole. */
@Composable
fun EventTimeline(
    items: List<EventItem>,
    now: LocalTime?,
    today: LocalDate,
    onEventClick: (EventItem) -> Unit,
    menuActions: EventMenuActions,
    onCompletedChange: (EventItem, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val startedCount = items.startedCount(now)
    Column(modifier = modifier) {
        items.forEachIndexed { index, item ->
            if (now != null && index == startedCount) NowMarker(now)
            key(item.key) {
                TimelineRow(
                    item = item,
                    isFirst = index == 0 || (now != null && index == startedCount),
                    isLast = index == items.lastIndex,
                    today = today,
                    menuActions = menuActions,
                    onClick = { onEventClick(item) },
                    onCompletedChange = { onCompletedChange(item, it) },
                )
            }
        }
        if (now != null && startedCount == items.size) NowMarker(now)
    }
}

/** How many go above the marker. All-day events have no start time and always do. */
private fun List<EventItem>.startedCount(now: LocalTime?): Int =
    if (now == null) size else count { it.startTime == null || it.startTime <= now }

@Composable
private fun TimelineRow(
    item: EventItem,
    isFirst: Boolean,
    isLast: Boolean,
    today: LocalDate,
    menuActions: EventMenuActions,
    onClick: () -> Unit,
    onCompletedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val event = item.event
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val time = if (event.isAllDay) stringResource(R.string.event_all_day) else item.startTime?.toTimeText()
    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .heightIn(min = 62.dp),
        horizontalArrangement = Arrangement.spacedBy(ColumnGap),
    ) {
        Text(
            text = time.orEmpty(),
            modifier = Modifier
                .width(timeColumnWidth())
                .padding(top = 2.dp)
                .saidElsewhere(),
            style = MaterialTheme.typography.labelLarge,
            color = mutedColor,
            textAlign = TextAlign.End,
        )
        TimelineNode(isCompleted = item.isCompleted, isFirst = isFirst, isLast = isLast)
        EventMenuBox(item, today, menuActions, Modifier.weight(1f)) { openMenu ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .combinedClickable(
                        onClickLabel = stringResource(
                            when {
                                item.meeting != null -> R.string.meeting_open
                                event.category == EventCategory.SHOPPING -> R.string.shopping_open
                                event.category == EventCategory.WORKOUT -> R.string.workout_open
                                else -> R.string.action_edit
                            },
                        ),
                        onLongClickLabel = openMenu?.let { stringResource(R.string.event_menu) },
                        onLongClick = openMenu,
                        onClick = onClick,
                    )
                    // Read together with the title.
                    .semantics { if (time != null) contentDescription = time }
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (item.isCompleted) mutedColor else MaterialTheme.colorScheme.onBackground,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else null,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        stringResource(event.type.label),
                        item.meeting?.let { stringResource(R.string.meeting_source) },
                        categoryText(item),
                        item.medicine?.let { medicineText(it) },
                        // Of a day still to come nobody knows whether it goes on.
                        if ((item.scheduledDate ?: today) <= today) streakText(item) else null,
                        event.description,
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = mutedColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (event.type.isCompletable) {
            CompletionToggle(title = event.title, isCompleted = item.isCompleted, onChange = onCompletedChange)
        }
    }
}

/** How much to take and, once it is nearly used up, how long it still lasts. */
@Composable
private fun medicineText(medicine: Medicine): String = listOfNotNull(
    stringResource(R.string.medicine_pieces, halvesText(medicine.halvesPerDose)),
    if (medicine.isRunningLow) daysLeftText(medicine) else null,
).joinToString(" · ")

/** Null until it has been done twice in a row. */
@Composable
private fun streakText(item: EventItem): String? = when {
    item.streak < 2 -> null
    item.event.recurrence == RecurrenceRule.Daily -> stringResource(R.string.habit_days_in_a_row, item.streak)
    else -> stringResource(R.string.habit_times_in_a_row, item.streak)
}

@Composable
private fun categoryText(item: EventItem): String? = when (item.event.category) {
    EventCategory.GENERAL -> null
    EventCategory.SHOPPING ->
        item.listProgress?.let { stringResource(R.string.shopping_progress, it.checked, it.total) }
            ?: stringResource(R.string.event_category_shopping)
    EventCategory.WORKOUT ->
        item.exerciseCount.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.workout_exercise_count, it, it) }
            ?: stringResource(R.string.event_category_workout)
}

@Composable
private fun TimelineNode(isCompleted: Boolean, isFirst: Boolean, isLast: Boolean) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val ringColor = MaterialTheme.colorScheme.outline
    val doneColor = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = Modifier
            .width(NodeWidth)
            .fillMaxHeight(),
    ) {
        val center = Offset(size.width / 2, NodeCenterY.toPx())
        val radius = size.width / 2
        val lineWidth = 2.dp.toPx()
        if (!isFirst) drawLine(lineColor, Offset(center.x, 0f), center.copy(y = center.y - radius), lineWidth)
        if (!isLast) drawLine(lineColor, center.copy(y = center.y + radius), Offset(center.x, size.height), lineWidth)
        if (isCompleted) {
            drawCircle(doneColor, radius, center)
        } else {
            drawCircle(ringColor, radius - lineWidth / 2, center, style = Stroke(lineWidth))
        }
    }
}

@Composable
internal fun CompletionToggle(title: String, isCompleted: Boolean, onChange: (Boolean) -> Unit) {
    val label = stringResource(R.string.event_completed_label, title)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .toggleable(value = isCompleted, role = Role.Checkbox, onValueChange = onChange)
            .semantics { contentDescription = label }
            .padding(3.dp)
            .then(
                if (isCompleted) {
                    Modifier.background(MaterialTheme.brandColors.accent, CircleShape)
                } else {
                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isCompleted) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun NowMarker(now: LocalTime, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .padding(bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(ColumnGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = now.toTimeText(),
            modifier = Modifier.width(timeColumnWidth()),
            style = MaterialTheme.typography.labelLarge,
            color = color,
            textAlign = TextAlign.End,
        )
        HorizontalDivider(modifier = Modifier.weight(1f), thickness = 2.dp, color = color)
        Text(text = stringResource(R.string.timeline_now), style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/**
 * Fits "08:00" on one line at any font size. Derived from the text's own size because Android scales
 * large and small sizes by different amounts.
 */
@Composable
private fun timeColumnWidth() = with(LocalDensity.current) {
    MaterialTheme.typography.labelLarge.fontSize.toDp() * 3.4f
}

@get:StringRes
internal val EventType.label: Int
    get() = when (this) {
        EventType.EVENT -> R.string.event_type_event
        EventType.TASK -> R.string.event_type_task
        EventType.ROUTINE -> R.string.event_type_routine
        EventType.REMINDER -> R.string.event_type_reminder
    }

@get:StringRes
internal val EventCategory.label: Int
    get() = when (this) {
        EventCategory.GENERAL -> R.string.event_category_general
        EventCategory.SHOPPING -> R.string.event_category_shopping
        EventCategory.WORKOUT -> R.string.event_category_workout
    }
