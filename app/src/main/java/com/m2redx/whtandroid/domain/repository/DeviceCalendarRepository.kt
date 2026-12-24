package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.CalendarSettings
import com.m2redx.whtandroid.domain.model.DeviceCalendar
import com.m2redx.whtandroid.domain.model.EventOccurrence
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

/** Reads the calendars on the phone and never changes them. Everything is empty without the user's permission. */
interface DeviceCalendarRepository {

    suspend fun getCalendars(): List<DeviceCalendar>

    /** Meetings from [from] to [to], both inclusive, in the calendars included by [settings]. In no particular order. */
    fun observeMeetings(
        from: LocalDate,
        to: LocalDate,
        displayZone: ZoneId,
        settings: CalendarSettings,
    ): Flow<List<EventOccurrence>>
}
