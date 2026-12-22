package com.m2redx.whtandroid.domain.model

import java.time.DayOfWeek
import java.time.LocalDate

/** The subset of iCalendar (RFC 5545) recurrence rules the app supports. */
sealed interface RecurrenceRule {

    fun matches(date: LocalDate): Boolean

    fun toRRule(): String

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

        private val DayOfWeek.rruleCode: String
            get() = name.take(2)
    }
}
