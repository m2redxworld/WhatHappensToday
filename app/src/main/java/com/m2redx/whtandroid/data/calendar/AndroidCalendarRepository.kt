package com.m2redx.whtandroid.data.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Instances
import android.util.Log
import androidx.core.content.ContextCompat
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.domain.model.CalendarSettings
import com.m2redx.whtandroid.domain.model.DeviceCalendar
import com.m2redx.whtandroid.domain.model.DeviceMeeting
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.repository.DeviceCalendarRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AndroidCalendarRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : DeviceCalendarRepository {

    override suspend fun getCalendars(): List<DeviceCalendar> = withContext(Dispatchers.IO) { readCalendars() }

    override fun observeMeetings(
        from: LocalDate,
        to: LocalDate,
        displayZone: ZoneId,
        settings: CalendarSettings,
    ): Flow<List<EventOccurrence>> = calendarChanges()
        .conflate()
        .map { readMeetings(from, to, displayZone, readCalendars().filter(settings::includes)) }
        // A sync reports many changes, most of them to other days.
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    /** Emits at once and after every change. */
    private fun calendarChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        // Without permission even registering fails.
        if (canRead()) context.contentResolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
        trySend(Unit)
        awaitClose { context.contentResolver.unregisterContentObserver(observer) }
    }

    private fun readCalendars(): List<DeviceCalendar> = query(
        uri = Calendars.CONTENT_URI,
        columns = arrayOf(
            Calendars._ID,
            Calendars.CALENDAR_DISPLAY_NAME,
            Calendars.ACCOUNT_NAME,
            Calendars.CALENDAR_ACCESS_LEVEL,
        ),
        // Leaves out calendars that the user has hidden in their calendar app.
        where = "${Calendars.VISIBLE} = 1",
    ) {
        DeviceCalendar(
            id = getLong(0),
            name = getString(1).orEmpty(),
            account = getString(2).orEmpty(),
            isOwn = getInt(3) >= Calendars.CAL_ACCESS_CONTRIBUTOR,
        )
    }

    private fun readMeetings(
        from: LocalDate,
        to: LocalDate,
        displayZone: ZoneId,
        calendars: List<DeviceCalendar>,
    ): List<EventOccurrence> {
        if (calendars.isEmpty()) return emptyList()
        // All-day events are stored as UTC days, so look a day further each way and trim afterwards.
        val uri = Instances.CONTENT_URI.buildUpon().run {
            ContentUris.appendId(this, from.minusDays(1).atStartOfDay(displayZone).toInstant().toEpochMilli())
            ContentUris.appendId(this, to.plusDays(2).atStartOfDay(displayZone).toInstant().toEpochMilli())
            build()
        }
        return query(
            uri = uri,
            columns = arrayOf(
                Instances.EVENT_ID,
                Instances.BEGIN,
                Instances.END,
                Instances.TITLE,
                Instances.EVENT_LOCATION,
                Instances.ALL_DAY,
            ),
            where = "${Instances.CALENDAR_ID} IN (${calendars.joinToString { it.id.toString() }})" +
                " AND (${Instances.STATUS} IS NULL OR ${Instances.STATUS} != ${Instances.STATUS_CANCELED})" +
                " AND (${Instances.SELF_ATTENDEE_STATUS} IS NULL" +
                " OR ${Instances.SELF_ATTENDEE_STATUS} != ${CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED})",
        ) {
            toOccurrences(displayZone)
        }.flatten().filter { it.date in from..to }
    }

    /** One occurrence, or one for each day of an all-day event that lasts longer. */
    private fun Cursor.toOccurrences(displayZone: ZoneId): List<EventOccurrence> {
        val eventId = getLong(0)
        val begin = Instant.ofEpochMilli(getLong(1))
        val end = Instant.ofEpochMilli(getLong(2))
        val isAllDay = getInt(5) == 1
        val event = Event(
            // The begin time tells the instances of a repeating meeting apart.
            id = "calendar-$eventId-${begin.toEpochMilli()}",
            title = getString(3).orEmpty().ifBlank { context.getString(R.string.meeting_untitled) },
            description = getString(4)?.trim()?.ifEmpty { null },
            type = EventType.EVENT,
            startAt = begin.toEpochMilli(),
            endAt = end.toEpochMilli(),
            isAllDay = isAllDay,
            timezone = displayZone.id,
            recurrenceRule = null,
            reminderMinutesBefore = null,
            isCompleted = false,
            createdAt = 0,
            updatedAt = 0,
        )
        val firstDay = begin.atZone(if (isAllDay) ZoneOffset.UTC else displayZone).toLocalDate()
        // The end of an all-day event is the start of the day after it.
        val lastDay = if (isAllDay) maxOf(firstDay, end.atZone(ZoneOffset.UTC).toLocalDate().minusDays(1)) else firstDay
        return generateSequence(firstDay) { it.plusDays(1) }.takeWhile { it <= lastDay }.map { day ->
            EventOccurrence(
                event = event,
                date = day,
                scheduledDate = day,
                startAt = begin.takeUnless { isAllDay },
                endAt = end.takeUnless { isAllDay },
                isCompleted = false,
                meeting = DeviceMeeting(eventId, begin, end),
            )
        }.toList()
    }

    private fun <T> query(uri: Uri, columns: Array<String>, where: String, read: Cursor.() -> T): List<T> {
        if (!canRead()) return emptyList()
        val cursor = try {
            context.contentResolver.query(uri, columns, where, null, null)
        } catch (e: RuntimeException) {
            // Another app answers this, and its failure must not take the user's own events off the screen.
            Log.e(TAG, "Could not read the phone's calendar", e)
            null
        }
        return cursor?.use { buildList { while (it.moveToNext()) add(it.read()) } }.orEmpty()
    }

    private fun canRead() = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
        PackageManager.PERMISSION_GRANTED

    private companion object {
        const val TAG = "CalendarRepository"
    }
}
