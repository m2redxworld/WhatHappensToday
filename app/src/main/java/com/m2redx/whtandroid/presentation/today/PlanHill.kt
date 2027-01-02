package com.m2redx.whtandroid.presentation.today

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.saidElsewhere
import com.m2redx.whtandroid.core.designsystem.paper.AttentionPaper
import com.m2redx.whtandroid.core.designsystem.paper.Paper
import com.m2redx.whtandroid.core.designsystem.paper.PlanArt
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.plan.planPicture
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.EventMenuActions
import com.m2redx.whtandroid.presentation.EventMenuBox
import com.m2redx.whtandroid.presentation.detailsText
import com.m2redx.whtandroid.presentation.openLabel
import java.time.Duration
import java.time.LocalDate

/** How much of a landscape a plan takes up. */
internal enum class PlanSize { LARGE, MEDIUM, SMALL }

/**
 * A plan written on a hill.
 *
 * @param isMissed adds that its time has passed, and a way to take it along to tomorrow.
 */
@Composable
internal fun PlanOnHill(
    item: EventItem,
    size: PlanSize,
    paper: Paper,
    today: LocalDate,
    onClick: () -> Unit,
    onCompletedChange: (Boolean) -> Unit,
    menuActions: EventMenuActions,
    modifier: Modifier = Modifier,
    isMissed: Boolean = false,
) {
    val event = item.event
    val time = when {
        event.isAllDay -> stringResource(R.string.event_all_day)
        isMissed -> item.startTime?.let { stringResource(R.string.today_missed_at, it.toTimeText()) }
        else -> item.startTime?.let { listOfNotNull(it.toTimeText(), item.durationText()).joinToString() }
    }
    val isLarge = size == PlanSize.LARGE
    Row(
        modifier = modifier
            .heightIn(min = 64.dp)
            .padding(bottom = if (isLarge) 10.dp else 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            EventMenuBox(item, today, menuActions) { openMenu ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .combinedClickable(
                            onClickLabel = stringResource(item.openLabel),
                            onLongClickLabel = openMenu?.let { stringResource(R.string.event_menu) },
                            onLongClick = openMenu,
                            onClick = onClick,
                        )
                        // Read together with the title.
                        .semantics { if (time != null) contentDescription = time }
                        .padding(vertical = 4.dp),
                ) {
                    if (time != null) {
                        Text(
                            text = time,
                            modifier = Modifier.saidElsewhere(),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    Text(
                        text = event.title,
                        style = titleStyle(event.title, size),
                        textDecoration = if (item.isCompleted) TextDecoration.LineThrough else null,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val details = detailsText(item, today, namesCategory = false)
                    if (details.isNotEmpty()) {
                        Text(
                            text = details,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (isLarge && event.type.isCompletable) {
                DonePill(event.title, item.isCompleted, paper, onCompletedChange, Modifier.padding(top = 6.dp))
            }
            if (isMissed && event.recurrence == null) {
                PaperButton(
                    text = stringResource(R.string.event_move_tomorrow),
                    paper = paper,
                    onClick = { menuActions.onMove(listOf(item), today.plusDays(1)) },
                    label = stringResource(R.string.today_move_tomorrow_label, event.title),
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }
        // Large letters need the room themselves.
        if (!isMissed && LocalDensity.current.fontScale <= MAX_SCALE_WITH_ART) {
            PlanArt(planPicture(event, isMeeting = item.meeting != null), if (isLarge) 124.dp else 70.dp)
        }
        if (!isLarge && event.type.isCompletable) PaperToggle(event.title, item.isCompleted, onCompletedChange)
    }
}

private const val MAX_SCALE_WITH_ART = 1.3f

/** Long titles are set smaller, so that they still fit beside their picture. */
@Composable
private fun titleStyle(title: String, size: PlanSize) = MaterialTheme.typography.headlineLarge.run {
    val longestWord = title.split(' ').maxOf { it.length }
    val isLong = title.length > 20 || longestWord > 10
    val fontSize = when (size) {
        PlanSize.LARGE -> if (isLong) 30.sp else if (title.length > 9) 38.sp else 48.sp
        PlanSize.MEDIUM -> if (isLong) 24.sp else if (title.length > 12) 30.sp else 36.sp
        PlanSize.SMALL -> if (isLong) 22.sp else if (title.length > 12) 26.sp else 30.sp
    }
    copy(fontSize = fontSize, lineHeight = fontSize * 1.08f)
}

@Composable
private fun EventItem.durationText(): String? {
    if (startTime == null || endTime == null || event.isAllDay || endTime <= startTime) return null
    val minutes = Duration.between(startTime, endTime).toMinutes().toInt()
    return when {
        minutes < 60 -> stringResource(R.string.duration_minutes, minutes)
        minutes % 60 == 0 -> stringResource(R.string.duration_hours, minutes / 60)
        else -> stringResource(R.string.duration_hours_minutes, minutes / 60, minutes % 60)
    }
}

/** The checkbox of the plan that matters most. */
@Composable
private fun DonePill(
    title: String,
    isCompleted: Boolean,
    paper: Paper,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.event_completed_label, title)
    // Yellow shines on the dark hills; on the light ones ink does.
    val colors = if (paper.content == AttentionPaper.content) {
        Paper(paper.content, AttentionPaper.color)
    } else {
        AttentionPaper
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(colors.color)
            .toggleable(value = isCompleted, role = Role.Checkbox, onValueChange = onChange)
            .semantics { contentDescription = label }
            .heightIn(min = 48.dp)
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.content)
        Text(
            text = stringResource(R.string.today_done),
            modifier = Modifier.saidElsewhere(),
            style = MaterialTheme.typography.titleMedium,
            color = colors.content,
        )
    }
}

/** A checkbox in the colour of what is written around it. */
@Composable
internal fun PaperToggle(title: String, isCompleted: Boolean, onChange: (Boolean) -> Unit) {
    val label = stringResource(R.string.event_completed_label, title)
    val color = LocalContentColor.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .toggleable(value = isCompleted, role = Role.Checkbox, onValueChange = onChange)
            .semantics { contentDescription = label }
            .padding(3.dp)
            .then(if (isCompleted) Modifier.background(color, CircleShape) else Modifier.border(3.dp, color, CircleShape)),
        contentAlignment = Alignment.Center,
    ) {
        if (isCompleted) {
            val tint = if (color == AttentionPaper.content) AttentionPaper.color else AttentionPaper.content
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(22.dp), tint = tint)
        }
    }
}

/** The colours of [paper] the other way round. */
@Composable
internal fun PaperButton(
    text: String,
    paper: Paper,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    @DrawableRes icon: Int? = null,
) = Button(
    onClick = onClick,
    modifier = modifier
        .heightIn(min = 48.dp)
        .semantics { if (label != null) contentDescription = label },
    colors = ButtonDefaults.buttonColors(containerColor = paper.content, contentColor = paper.color),
) {
    if (icon != null) Icon(painterResource(icon), contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(20.dp))
    Text(text, style = MaterialTheme.typography.titleMedium)
}
