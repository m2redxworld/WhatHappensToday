package com.m2redx.whtandroid.data.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.m2redx.whtandroid.domain.model.CalendarSettings
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** Uses a calendar of its own in the device's real calendar store, and removes it afterwards. */
class AndroidCalendarRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    private val repository = AndroidCalendarRepository(context)
    private val monday = LocalDate.of(2031, 3, 3)
    private var calendarId = 0L

    @Before
    fun createCalendar() {
        // The app itself never asks for write access; the test borrows it from the shell.
        automation.adoptShellPermissionIdentity(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
        calendarId = insert(
            Calendars.CONTENT_URI.asSyncAdapter(),
            Calendars.ACCOUNT_NAME to ACCOUNT,
            Calendars.ACCOUNT_TYPE to CalendarContract.ACCOUNT_TYPE_LOCAL,
            Calendars.NAME to "Test",
            Calendars.CALENDAR_DISPLAY_NAME to "Test",
            Calendars.CALENDAR_ACCESS_LEVEL to Calendars.CAL_ACCESS_OWNER,
            Calendars.OWNER_ACCOUNT to ACCOUNT,
            Calendars.VISIBLE to 1,
            Calendars.SYNC_EVENTS to 1,
        )
    }

    @After
    fun deleteCalendar() {
        val uri = ContentUris.withAppendedId(Calendars.CONTENT_URI, calendarId).asSyncAdapter()
        context.contentResolver.delete(uri, null, null)
        automation.dropShellPermissionIdentity()
    }

    @Test
    fun repeatingMeetingAppearsOnEachOfItsDays() = runBlocking {
        val start = monday.atTime(10, 30).atZone(ZONE).toInstant().toEpochMilli()
        insertEvent(
            "Toplantı",
            Events.DTSTART to start,
            Events.DURATION to "PT1H",
            Events.RRULE to "FREQ=WEEKLY;COUNT=3",
            Events.EVENT_LOCATION to "Oda 1",
        )

        val found = meetings(monday, monday.plusDays(7))

        assertEquals(listOf(monday, monday.plusDays(7)), found.map { it.date }.sorted())
        assertEquals(LocalTime.of(10, 30), found.first().startAt?.atZone(ZONE)?.toLocalTime())
        assertEquals("Oda 1", found.first().event.description)
    }

    @Test
    fun allDayMeetingCoversExactlyItsDays() = runBlocking {
        insertEvent(
            "Konferans",
            Events.DTSTART to monday.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            Events.DTEND to monday.plusDays(2).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            Events.ALL_DAY to 1,
            zone = "UTC",
        )

        val found = meetings(monday.minusDays(2), monday.plusDays(5))

        assertEquals(listOf(monday, monday.plusDays(1)), found.map { it.date }.sorted())
        assertNull(found.first().startAt)
        assertEquals(1, meetings(monday.plusDays(1), monday.plusDays(1)).size)
    }

    @Test
    fun cancelledMeetingsAndOtherCalendarsAreLeftOut() = runBlocking {
        val start = monday.atTime(9, 0).atZone(ZONE).toInstant().toEpochMilli()
        val times = arrayOf<Pair<String, Any>>(Events.DTSTART to start, Events.DTEND to start + 3_600_000)
        insertEvent("İptal", *times, Events.STATUS to Events.STATUS_CANCELED)
        insertEvent("Geçerli", *times)

        assertEquals(listOf("Geçerli"), meetings(monday, monday).map { it.event.title })
        assertEquals(0, meetings(monday, monday, CalendarSettings(true, selectedIds = emptySet())).size)
    }

    private suspend fun meetings(
        from: LocalDate,
        to: LocalDate,
        settings: CalendarSettings = CalendarSettings(isEnabled = true, selectedIds = setOf(calendarId)),
    ) = repository.observeMeetings(from, to, ZONE, settings).first()

    private fun insertEvent(title: String, vararg values: Pair<String, Any>, zone: String = ZONE.id) = insert(
        Events.CONTENT_URI,
        Events.CALENDAR_ID to calendarId,
        Events.TITLE to title,
        Events.EVENT_TIMEZONE to zone,
        *values,
    )

    private fun insert(uri: Uri, vararg values: Pair<String, Any>): Long {
        val content = ContentValues()
        values.forEach { (key, value) ->
            when (value) {
                is String -> content.put(key, value)
                is Int -> content.put(key, value)
                is Long -> content.put(key, value)
            }
        }
        return ContentUris.parseId(checkNotNull(context.contentResolver.insert(uri, content)))
    }

    private fun Uri.asSyncAdapter() = buildUpon()
        .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
        .appendQueryParameter(Calendars.ACCOUNT_NAME, ACCOUNT)
        .appendQueryParameter(Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
        .build()

    private companion object {
        const val ACCOUNT = "wht-test"
        val ZONE: ZoneId = ZoneId.of("Europe/Istanbul")
    }
}
