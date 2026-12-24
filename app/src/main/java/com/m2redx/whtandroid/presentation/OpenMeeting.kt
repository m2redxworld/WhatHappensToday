package com.m2redx.whtandroid.presentation

import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.domain.model.DeviceMeeting

/** Shows the meeting in the phone's calendar app, the only place where it can be changed. */
internal fun Context.openMeeting(meeting: DeviceMeeting) {
    val intent = Intent(Intent.ACTION_VIEW)
        .setData(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, meeting.eventId))
        // Without these, a repeating meeting would open on its first day.
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, meeting.begin.toEpochMilli())
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, meeting.end.toEpochMilli())
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.meeting_no_calendar_app, Toast.LENGTH_LONG).show()
    }
}
