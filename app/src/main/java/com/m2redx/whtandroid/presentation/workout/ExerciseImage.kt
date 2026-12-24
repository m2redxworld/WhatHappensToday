package com.m2redx.whtandroid.presentation.workout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Shows how an exercise is done. Has no description of its own, because the name always stands beside it. */
@Composable
internal fun ExerciseImage(figure: ExerciseFigure, size: Dp, modifier: Modifier = Modifier) {
    val end = remember(figure) { parseShapes(figure.end) }
    val start = remember(figure) { parseShapes(figure.start) }
    val props = remember(figure) { parseShapes(figure.props) }
    val body = MaterialTheme.colorScheme.onSurface
    val equipment = MaterialTheme.colorScheme.primary
    val still = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    Canvas(modifier = modifier.size(size)) {
        scale(this.size.minDimension / GRID, pivot = Offset.Zero) {
            props.forEach { drawShape(it, still, still) }
            start.forEach { drawShape(it, body.copy(alpha = START_ALPHA), equipment.copy(alpha = START_ALPHA)) }
            end.forEach { drawShape(it, body, equipment) }
        }
    }
}

/** @property radius only for rings. */
internal data class Shape(val type: Char, val points: List<Offset>, val radius: Float?)

/** Reads the notation described at [ExerciseFigure]. */
internal fun parseShapes(text: String): List<Shape> = text.split(" ").filter { it.isNotEmpty() }.map { token ->
    val numbers = token.drop(1).split(":").map { point -> point.split(",").map(String::toFloat) }
    Shape(
        type = token.first(),
        points = numbers.map { Offset(it[0], it[1]) },
        radius = numbers.first().getOrNull(2),
    )
}

private fun DrawScope.drawShape(shape: Shape, body: Color, equipment: Color) {
    val first = shape.points.first()
    when (shape.type) {
        'h' -> drawCircle(body, radius = 3.4f, center = first)
        'l' -> drawPath(shape.points.toPath(), body, style = line(2.6f))
        'b' -> drawPath(shape.points.toPath(), equipment, style = line(1.4f))
        'w' -> drawCircle(equipment, radius = 4f, center = first, style = Stroke(2f))
        'd' -> drawCircle(equipment, radius = 2.6f, center = first)
        'o' -> drawCircle(equipment, radius = shape.radius ?: 4f, center = first, style = Stroke(1.6f))
        'a' -> {
            val tip = shape.points.last()
            val angle = atan2(tip.y - first.y, tip.x - first.x)
            fun barb(turn: Double) = tip + Offset(cos(angle + turn).toFloat(), sin(angle + turn).toFloat()) * 3.5f
            drawPath(listOf(first, tip).toPath(), equipment, style = line(1.4f))
            drawPath(listOf(barb(PI - 0.6), tip, barb(PI + 0.6)).toPath(), equipment, style = line(1.4f))
        }
        else -> error("Unknown shape ${shape.type}")
    }
}

private fun line(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)

private fun List<Offset>.toPath() = Path().also { path ->
    path.moveTo(first().x, first().y)
    drop(1).forEach { path.lineTo(it.x, it.y) }
}

internal const val GRID = 48f
private const val START_ALPHA = 0.3f

@PreviewLightDark
@Composable
private fun ExerciseImagesPreview() {
    WhtTheme {
        Surface {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExerciseFigure.entries.forEach { ExerciseImage(it, size = 56.dp) }
            }
        }
    }
}
