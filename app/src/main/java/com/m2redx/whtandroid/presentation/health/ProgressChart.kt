package com.m2redx.whtandroid.presentation.health

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.core.time.toShortDateText
import com.m2redx.whtandroid.domain.health.ProgressPoint
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * One value a day from [from] to [to]: bars for totals, a line for something that grows. Tapping picks the nearest day.
 * Says nothing to screen readers, so the values have to be told next to it.
 *
 * @param goal drawn as a dashed line.
 */
@Composable
internal fun ProgressChart(
    points: List<ProgressPoint>,
    from: LocalDate,
    to: LocalDate,
    isLine: Boolean,
    selected: ProgressPoint?,
    onSelect: (ProgressPoint) -> Unit,
    modifier: Modifier = Modifier,
    daysBetweenLabels: Int = 10,
    goal: Double? = null,
) {
    val textMeasurer = rememberTextMeasurer()
    val scale = remember(points, isLine, goal) {
        chartScale(points.map { it.value } + listOfNotNull(goal), startAtZero = !isLine)
    }
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val yLabels = remember(scale, labelStyle, textMeasurer) {
        scale.ticks.map { textMeasurer.measure(it.toNumberText(), labelStyle) }
    }
    val colors = ChartColors(
        mark = MaterialTheme.colorScheme.primary,
        grid = MaterialTheme.colorScheme.outlineVariant,
        surface = MaterialTheme.colorScheme.surfaceContainer,
        goal = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val days = (ChronoUnit.DAYS.between(from, to) + 1).toInt()
    val currentOnSelect by rememberUpdatedState(onSelect)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .pointerInput(points, days, yLabels) {
                detectTapGestures { tap ->
                    val plot = plotArea(size.width.toFloat(), size.height.toFloat(), yLabels)
                    points.minByOrNull { abs(plot.xOf(it.date, from, days) - tap.x) }?.let(currentOnSelect)
                }
            },
    ) {
        val plot = plotArea(size.width, size.height, yLabels)
        scale.ticks.forEachIndexed { index, tick ->
            val y = plot.bottom - plot.height * scale.fraction(tick)
            drawLine(colors.grid, Offset(plot.left, y), Offset(plot.right, y), strokeWidth = 1.dp.toPx())
            val label = yLabels[index]
            drawText(label, topLeft = Offset(plot.left - 8.dp.toPx() - label.size.width, y - label.size.height / 2f))
        }
        drawDates(textMeasurer, labelStyle, plot, from, days, daysBetweenLabels)

        fun position(point: ProgressPoint) =
            Offset(plot.xOf(point.date, from, days), plot.bottom - plot.height * scale.fraction(point.value))
        if (isLine) {
            drawProgressLine(points.map(::position), selected?.let(::position), colors)
        } else {
            val width = (plot.width / days * 0.7f).coerceAtMost(24.dp.toPx())
            // Mixed with the background rather than transparent, so that the grid does not show through.
            val faded = colors.mark.copy(alpha = 0.45f).compositeOver(colors.surface)
            points.forEach { point ->
                val color = if (point == selected) colors.mark else faded
                drawBar(position(point), plot.bottom, width, color)
            }
        }
        if (goal != null) {
            val y = plot.bottom - plot.height * scale.fraction(goal)
            val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
            drawLine(colors.goal, Offset(plot.left, y), Offset(plot.right, y), strokeWidth = 2.dp.toPx(), pathEffect = dash)
        }
    }
}

private class ChartColors(val mark: Color, val grid: Color, val surface: Color, val goal: Color)

/** Leaves room for the values on the left and the dates below. */
private fun Density.plotArea(width: Float, height: Float, labels: List<TextLayoutResult>) = Rect(
    left = labels.maxOf { it.size.width } + 8.dp.toPx(),
    top = 8.dp.toPx(),
    right = width,
    bottom = height - maxOf(24.dp.toPx(), labels.maxOf { it.size.height } + 8.dp.toPx()),
)

/** The middle of the day's column. */
private fun Rect.xOf(date: LocalDate, from: LocalDate, days: Int): Float =
    left + width * (ChronoUnit.DAYS.between(from, date) + 0.5f) / days

/** Counts back from the last day, which always gets a label. Leaves out those there is no room for. */
private fun DrawScope.drawDates(
    textMeasurer: TextMeasurer,
    style: TextStyle,
    plot: Rect,
    from: LocalDate,
    days: Int,
    daysBetween: Int,
) {
    var end = size.width
    for (index in days - 1 downTo 0 step daysBetween) {
        val date = from.plusDays(index.toLong())
        val label = textMeasurer.measure(date.toShortDateText(), style)
        val x = (plot.xOf(date, from, days) - label.size.width / 2f)
            .coerceAtMost(size.width - label.size.width)
            .coerceAtLeast(0f)
        if (x + label.size.width > end) continue
        drawText(label, topLeft = Offset(x, size.height - label.size.height))
        end = x - 6.dp.toPx()
    }
}

private fun DrawScope.drawBar(top: Offset, bottom: Float, width: Float, color: Color) {
    val radius = CornerRadius(4.dp.toPx().coerceAtMost(width / 2))
    val bar = RoundRect(
        rect = Rect(Offset(top.x - width / 2, top.y), Size(width, bottom - top.y)),
        topLeft = radius,
        topRight = radius,
    )
    drawPath(Path().apply { addRoundRect(bar) }, color)
}

private fun DrawScope.drawProgressLine(positions: List<Offset>, selected: Offset?, colors: ChartColors) {
    val path = Path().apply {
        positions.forEachIndexed { index, it -> if (index == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) }
    }
    drawPath(path, colors.mark, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    positions.forEach { center ->
        val radius = if (center == selected) 7.dp else 4.dp
        drawCircle(colors.surface, radius = (radius + 2.dp).toPx(), center = center)
        drawCircle(colors.mark, radius = radius.toPx(), center = center)
    }
}
