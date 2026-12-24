package com.m2redx.whtandroid.data.local

import com.m2redx.whtandroid.domain.model.EventDay
import java.time.LocalDate

/** Stands for "no particular day". Easier to query than null, and the real day 0 is in 1970. */
const val ONE_OFF_DAY = 0L

val EventDay.epochDayKey: Long get() = date?.toEpochDay() ?: ONE_OFF_DAY

fun eventDayOf(eventId: String, epochDay: Long) =
    EventDay(eventId, epochDay.takeIf { it != ONE_OFF_DAY }?.let(LocalDate::ofEpochDay))
