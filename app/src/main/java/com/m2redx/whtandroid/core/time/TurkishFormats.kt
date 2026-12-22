package com.m2redx.whtandroid.core.time

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The interface is Turkish only, so dates must not follow the device language. */
private val Turkish: Locale = Locale.forLanguageTag("tr-TR")
private val DayAndMonth = DateTimeFormatter.ofPattern("d MMMM EEEE", Turkish)
private val HourAndMinute = DateTimeFormatter.ofPattern("HH:mm", Turkish)

/** For example "22 Aralık Salı". */
fun LocalDate.toDayText(): String = format(DayAndMonth)

/** For example "14:00". */
fun LocalTime.toTimeText(): String = format(HourAndMinute)
