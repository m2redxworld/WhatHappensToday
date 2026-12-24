package com.m2redx.whtandroid.presentation.health

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** Round numbers for the grid lines of a chart. The first and last are the ends of the axis. */
internal data class ChartScale(val ticks: List<Double>) {
    /** 0 at the bottom of the axis and 1 at its top. */
    fun fraction(value: Double): Float = ((value - ticks.first()) / (ticks.last() - ticks.first())).toFloat()
}

/**
 * @param startAtZero needed for bars, whose length stands for the value. Lines may start higher, so that small
 *   progress can be seen.
 */
internal fun chartScale(values: List<Double>, startAtZero: Boolean): ChartScale {
    val high = values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    val lowest = values.minOrNull() ?: 0.0
    val low = if (startAtZero) 0.0 else lowest - (high - lowest).coerceAtLeast(high * 0.1) / 2
    val step = roundStep((high - low) / WANTED_STEPS)
    val first = (floor(low / step) * step).coerceAtLeast(0.0)
    val steps = ceil((high - first) / step - ROUNDING).toInt().coerceAtLeast(1)
    return ChartScale(List(steps + 1) { first + it * step })
}

/** 1, 2 or 5 times a power of ten, and never a fraction. */
private fun roundStep(step: Double): Double {
    val power = 10.0.pow(floor(log10(step)))
    val rounded = listOf(1.0, 2.0, 5.0, 10.0).first { step <= it * power + ROUNDING } * power
    return rounded.coerceAtLeast(1.0)
}

private const val WANTED_STEPS = 3
private const val ROUNDING = 1e-9
