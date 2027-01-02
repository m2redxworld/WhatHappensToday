package com.m2redx.whtandroid.presentation.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.paper.Coral
import com.m2redx.whtandroid.core.designsystem.paper.Ink
import com.m2redx.whtandroid.core.designsystem.paper.Paper
import com.m2redx.whtandroid.core.designsystem.paper.PaperWhite
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.presentation.EventItem

/** A hammock between two trees, for a day without plans. Decoration only. */
@Composable
internal fun EmptyScene(ground: Color, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp),
    ) {
        val hill = Path().apply {
            moveTo(0f, 168.dp.toPx())
            cubicTo(size.width * 0.3f, 190.dp.toPx(), size.width * 0.5f, 110.dp.toPx(), size.width, 160.dp.toPx())
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(hill, ground)
        val left = center.x - 114.dp.toPx()
        val right = center.x + 112.dp.toPx()
        tree(Offset(left, 78.dp.toPx()), crown = 58.dp.toPx(), foot = 238.dp.toPx(), leaves = Color(0xFF17665F))
        tree(Offset(right, 112.dp.toPx()), crown = 44.dp.toPx(), foot = 228.dp.toPx(), leaves = Color(0xFF2E9C7C))
        val top = 158.dp.toPx()
        drawPath(
            Path().apply {
                moveTo(left, top)
                quadraticTo(center.x, top + 128.dp.toPx(), right, top)
                quadraticTo(center.x, top + 66.dp.toPx(), left, top)
                close()
            },
            Coral,
        )
        drawPath(
            Path().apply {
                moveTo(center.x - 66.dp.toPx(), top + 38.dp.toPx())
                quadraticTo(center.x, top + 92.dp.toPx(), center.x + 64.dp.toPx(), top + 38.dp.toPx())
            },
            PaperWhite,
            style = Stroke(8.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.tree(top: Offset, crown: Float, foot: Float, leaves: Color) {
    drawLine(Ink, top, Offset(top.x, foot), strokeWidth = 10.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(leaves, crown, top)
    drawCircle(leaves, crown * 0.62f, top + Offset(-crown * 0.6f, crown * 0.66f))
    drawCircle(leaves, crown * 0.65f, top + Offset(crown * 0.62f, crown * 0.66f))
}

@Composable
internal fun EmptyActions(isToday: Boolean, links: TodayLinks, paper: Paper, modifier: Modifier = Modifier) = FlowRow(
    modifier = modifier.padding(bottom = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
) {
    PaperButton(stringResource(R.string.today_add_plan), paper, links.onAddClick, icon = R.drawable.ic_add)
    if (isToday) {
        PaperButton(
            text = stringResource(R.string.today_see_suggestions),
            paper = Paper(color = Ink, content = PaperWhite),
            onClick = links.onSuggestionsClick,
        )
    }
}

/** What an empty day is the eve of. */
@Composable
internal fun TomorrowFirst(item: EventItem, onClick: () -> Unit, modifier: Modifier = Modifier) = Column(modifier = modifier) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(top = 4.dp, bottom = 12.dp),
    ) {
        val time = item.startTime?.takeUnless { item.event.isAllDay }?.toTimeText()
        Text(
            text = if (time == null) stringResource(R.string.day_tomorrow) else stringResource(R.string.today_tomorrow_at, time),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = item.event.title,
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
