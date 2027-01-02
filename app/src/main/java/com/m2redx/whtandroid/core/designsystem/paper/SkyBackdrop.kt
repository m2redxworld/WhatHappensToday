package com.m2redx.whtandroid.core.designsystem.paper

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.sin

/** How far the sun or moon stands above the horizon: highest at noon, half set by the end of the evening. */
internal fun sunHeight(time: LocalTime, sky: SkyTime): Dp {
    val hours = time.toSecondOfDay() / 3600f
    return when (sky) {
        SkyTime.DAY -> 30.dp + 65.dp * sin((hours - 6) / 11 * PI.toFloat())
        SkyTime.EVENING -> 45.dp - 15.dp * (hours - 17)
        SkyTime.NIGHT -> 85.dp
    }
}

/**
 * The sky with the sun or the moon. Decoration only.
 *
 * @param sunY read while drawing, so it can be animated cheaply.
 */
@Composable
fun SkyBackdrop(time: SkyTime, sunY: () -> Dp, sunRadius: Dp, modifier: Modifier = Modifier) {
    val colors = time.colors
    Canvas(modifier = modifier) {
        drawRect(colors.sky.color)
        val center = Offset(size.width - 105.dp.toPx(), sunY().toPx())
        val radius = sunRadius.toPx()
        colors.rings.forEachIndexed { index, color -> drawCircle(color, radius * RingSizes[index], center) }
        if (time == SkyTime.NIGHT) {
            Stars.forEach { (x, y, starSize) -> drawStar(center + Offset(x.dp.toPx(), y.dp.toPx()), starSize.dp.toPx()) }
            drawPath(moonPath(center, radius * 0.92f), colors.sun)
        } else {
            drawCircle(colors.sun, radius, center)
        }
    }
}

private val RingSizes = listOf(3.6f, 2.7f, 1.85f)

/** Across and down from the moon, and size. All near it, away from what is written on the sky. */
private val Stars = listOf(
    Triple(-88f, 58f, 8f),
    Triple(78f, 44f, 6f),
    Triple(70f, -52f, 9f),
    Triple(30f, -30f, 5f),
)

private fun moonPath(center: Offset, radius: Float) = Path.combine(
    PathOperation.Difference,
    Path().apply { addOval(Rect(center, radius)) },
    Path().apply { addOval(Rect(center + Offset(radius * 0.68f, -radius * 0.48f), radius * 0.84f)) },
)

private fun DrawScope.drawStar(center: Offset, size: Float) {
    val waist = size * 0.28f
    drawPath(
        Path().apply {
            moveTo(center.x, center.y - size)
            lineTo(center.x + waist, center.y - waist)
            lineTo(center.x + size, center.y)
            lineTo(center.x + waist, center.y + waist)
            lineTo(center.x, center.y + size)
            lineTo(center.x - waist, center.y + waist)
            lineTo(center.x - size, center.y)
            lineTo(center.x - waist, center.y - waist)
            close()
        },
        Sunny,
    )
}
