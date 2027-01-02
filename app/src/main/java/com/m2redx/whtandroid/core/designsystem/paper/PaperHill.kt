package com.m2redx.whtandroid.core.designsystem.paper

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

internal val WaveHeight = 16.dp

/**
 * A sheet of paper with a wavy top edge.
 *
 * @param above the colour seen over the edge; null where that is the sky.
 * @param seed gives each sheet an edge of its own.
 */
fun Modifier.paperHill(color: Color, above: Color?, seed: Int, waveHeight: Dp = WaveHeight): Modifier = this
    .drawWithCache {
        val path = hillPath(size, waveHeight.toPx(), seed)
        onDrawBehind {
            if (above != null) drawRect(above)
            drawPath(path, color)
        }
    }
    .padding(top = waveHeight)

private fun hillPath(size: Size, waveHeight: Float, seed: Int) = Path().apply {
    fun edge(part: Float) = waveHeight / 2 * (1 - sin(part * 2f * PI.toFloat() * 0.85f + seed * 1.9f))
    moveTo(0f, size.height)
    for (step in 0..EDGE_STEPS) {
        val part = step / EDGE_STEPS.toFloat()
        lineTo(size.width * part, edge(part))
    }
    lineTo(size.width, size.height)
    close()
}

private const val EDGE_STEPS = 72
