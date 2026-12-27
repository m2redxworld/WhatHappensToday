package com.m2redx.whtandroid.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month

/** The subset of iCalendar (RFC 5545) recurrence rules the app supports. */
sealed interface RecurrenceRule {

    fun matches(date: LocalDate): Boolean

    fun toRRule(): String

    /** The first day it takes place on or after [date]. */
    fun firstFrom(date: LocalDate): LocalDate = generateSequence(date) { it.plusDays(1) }.first(::matches)

    data object Daily : RecurrenceRule {
        override fun matches(date: LocalDate) = true

        override fun toRRule() = "FREQ=DAILY"
    }

    data class Weekly(val days: Set<DayOfWeek>) : RecurrenceRule {
        init {
            require(days.isNotEmpty()) { "A weekly rule needs at least one day" }
        }

        override fun matches(date: LocalDate) = date.dayOfWeek in days

        override fun toRRule() =
            "FREQ=WEEKLY;BYDAY=" + days.sorted().joinToString(",") { it.rruleCode }
    }

    /** @property day the last day of the month in months that are shorter. */
    data class Monthly(val day: Int) : RecurrenceRule {
        init {
            require(day in 1..31) { "No month has a day $day" }
        }

        override fun matches(date: LocalDate) = date.isDayOfMonth(day)

        override fun toRRule() = "FREQ=MONTHLY;" + dayRule(day)
    }

    /** @property day 29 February is the 28th in most years. */
    data class Yearly(val month: Month, val day: Int) : RecurrenceRule {
        init {
            require(day in 1..month.maxLength()) { "$month has no day $day" }
        }

        override fun matches(date: LocalDate) = date.month == month && date.isDayOfMonth(day)

        override fun toRRule() = "FREQ=YEARLY;BYMONTH=${month.value};" + dayRule(day, isAlwaysThere = day <= month.minLength())
    }

    companion object {
        /** Returns null when [text] is malformed or uses a feature the app does not support. */
        fun parse(text: String): RecurrenceRule? {
            val pairs = text.removePrefix("RRULE:").split(";").map { part ->
                val key = part.substringBefore("=", missingDelimiterValue = "")
                key to part.substringAfter("=")
            }
            val parts = pairs.toMap()
            if (parts.size != pairs.size) return null

            return when (parts["FREQ"]) {
                "DAILY" -> Daily.takeIf { parts.keys == setOf("FREQ") }
                "WEEKLY" -> parseWeekly(parts)
                "MONTHLY" -> (1..31).map(::Monthly).find { it.toRRule() == text.removePrefix("RRULE:") }
                "YEARLY" -> Month.entries.flatMap { month -> (1..month.maxLength()).map { Yearly(month, it) } }
                    .find { it.toRRule() == text.removePrefix("RRULE:") }
                else -> null
            }
        }

        private fun parseWeekly(parts: Map<String, String>): Weekly? {
            if (parts.keys != setOf("FREQ", "BYDAY")) return null
            val days = parts.getValue("BYDAY").split(",").map { code ->
                DayOfWeek.entries.find { it.rruleCode == code } ?: return null
            }
            return Weekly(days.toSet())
        }

        private fun LocalDate.isDayOfMonth(day: Int) = dayOfMonth == minOf(day, lengthOfMonth())

        /**
         * Months without the day would be skipped, so the last one there is of the 28th up to [day] is asked for.
         */
        private fun dayRule(day: Int, isAlwaysThere: Boolean = day <= 28) =
            if (isAlwaysThere) "BYMONTHDAY=$day" else "BYMONTHDAY=${(28..day).joinToString(",")};BYSETPOS=-1"

        private val DayOfWeek.rruleCode: String
            get() = name.take(2)
    }
}
