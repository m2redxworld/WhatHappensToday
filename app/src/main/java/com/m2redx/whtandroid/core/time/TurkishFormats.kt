package com.m2redx.whtandroid.core.time

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** The interface is Turkish only, so dates must not follow the device language. */
val TurkishLocale: Locale = Locale.forLanguageTag("tr-TR")
private val DayAndMonth = DateTimeFormatter.ofPattern("d MMMM EEEE", TurkishLocale)
private val FullDate = DateTimeFormatter.ofPattern("d MMMM yyyy EEEE", TurkishLocale)
private val ShortDate = DateTimeFormatter.ofPattern("d MMM", TurkishLocale)
private val HourAndMinute = DateTimeFormatter.ofPattern("HH:mm", TurkishLocale)

/** For example "22 Aralık 2026 Salı". */
fun LocalDate.toFullDateText(): String = format(FullDate)

/** For example "22 Aralık Salı". */
fun LocalDate.toDayText(): String = format(DayAndMonth)

/** For example "22 Ara". */
fun LocalDate.toShortDateText(): String = format(ShortDate)

/** For example "14:00". */
fun LocalTime.toTimeText(): String = format(HourAndMinute)

/** For example "Salı". */
fun DayOfWeek.toDayName(): String = getDisplayName(TextStyle.FULL, TurkishLocale)

/** For example "Sal". */
fun DayOfWeek.toShortDayName(): String = getDisplayName(TextStyle.SHORT, TurkishLocale)

/** For example "Aralık". */
fun YearMonth.toMonthName(): String = month.getDisplayName(TextStyle.FULL_STANDALONE, TurkishLocale)
