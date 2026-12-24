package com.m2redx.whtandroid.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** @property end the last day; null while it goes on, or when it was never entered. */
data class Period(val start: LocalDate, val end: LocalDate? = null) {

    /** Not once it is so long ago that the end must have been forgotten. */
    fun isOngoing(today: LocalDate): Boolean = end == null && ChronoUnit.DAYS.between(start, today) < LONGEST_PERIOD_DAYS

    fun overlaps(other: Period): Boolean = start <= (other.end ?: other.start) && other.start <= (end ?: start)

    companion object {
        const val LONGEST_PERIOD_DAYS = 14
    }
}

/** What earlier periods say about the next one. Averages, so only an estimate. */
data class CycleForecast(
    val cycleDays: Int,
    val periodDays: Int,
    val nextStart: LocalDate,
    /** False while there are too few periods, and usual lengths are assumed. */
    val isPersonal: Boolean,
)

/** Null without a period, or when the last one is too long ago to count on from there. */
fun List<Period>.forecast(today: LocalDate): CycleForecast? {
    val periods = sortedBy { it.start }
    val last = periods.lastOrNull() ?: return null
    val cycles = periods.zipWithNext { a, b -> ChronoUnit.DAYS.between(a.start, b.start).toInt() }
        // Anything else is most likely a period that was not entered.
        .filter { it in PossibleCycle }
        .takeLast(COUNTED_CYCLES)
    val lengths = periods.mapNotNull { it.lengthOrNull }.takeLast(COUNTED_CYCLES)
    val cycleDays = if (cycles.isEmpty()) USUAL_CYCLE_DAYS else cycles.average().roundToInt()
    val nextStart = last.start.plusDays(cycleDays.toLong())
    if (today >= nextStart.plusDays(cycleDays.toLong())) return null
    return CycleForecast(
        cycleDays = cycleDays,
        periodDays = if (lengths.isEmpty()) USUAL_PERIOD_DAYS else lengths.average().roundToInt(),
        nextStart = nextStart,
        isPersonal = cycles.isNotEmpty(),
    )
}

enum class CycleDay { ENTERED, EXPECTED }

/** For the calendar: the entered days, and the expected ones of the next few cycles. */
fun List<Period>.toCycleDays(today: LocalDate): Map<LocalDate, CycleDay> = buildMap {
    val forecast = forecast(today)
    if (forecast != null) {
        fun expect(start: LocalDate) =
            days(start, start.plusDays(forecast.periodDays - 1L)).filter { it > today }.forEach { put(it, CycleDay.EXPECTED) }
        this@toCycleDays.maxBy { it.start }.takeIf { it.isOngoing(today) }?.let { expect(it.start) }
        repeat(EXPECTED_CYCLES) { expect(forecast.nextStart.plusDays(it.toLong() * forecast.cycleDays)) }
    }
    this@toCycleDays.forEach { period ->
        val end = period.end ?: if (period.isOngoing(today)) today else period.start
        days(period.start, end).forEach { put(it, CycleDay.ENTERED) }
    }
}

private val Period.lengthOrNull: Int? get() = end?.let { ChronoUnit.DAYS.between(start, it).toInt() + 1 }

private fun days(from: LocalDate, to: LocalDate) = generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }

private val PossibleCycle = 15..60
private const val COUNTED_CYCLES = 6
private const val USUAL_CYCLE_DAYS = 28
private const val USUAL_PERIOD_DAYS = 5
private const val EXPECTED_CYCLES = 3
