package com.m2redx.whtandroid.sample

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.RecurrenceRule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Events for trying out the UI, placed around [today]. */
internal fun sampleEvents(today: LocalDate, zone: ZoneId, now: Long): List<Event> {
    fun LocalDateTime.millis() = atZone(zone).toInstant().toEpochMilli()

    fun sample(
        id: String,
        title: String,
        type: EventType,
        start: LocalDateTime?,
        end: LocalDateTime? = null,
        description: String? = null,
        isAllDay: Boolean = false,
        recurrence: RecurrenceRule? = null,
        reminderMinutesBefore: Int? = null,
        isCompleted: Boolean = false,
        category: EventCategory = EventCategory.GENERAL,
    ) = Event(
        id = "sample-$id",
        title = title,
        description = description,
        type = type,
        startAt = start?.millis(),
        endAt = end?.millis(),
        isAllDay = isAllDay,
        timezone = zone.id,
        recurrenceRule = recurrence?.toRRule(),
        reminderMinutesBefore = reminderMinutesBefore,
        isCompleted = isCompleted,
        createdAt = now,
        updatedAt = now,
        category = category,
    )

    val tomorrow = today.plusDays(1)
    return listOf(
        sample(
            id = "groceries",
            title = "Marketten süt ve kahve al",
            type = EventType.TASK,
            start = today.atStartOfDay(),
            isAllDay = true,
            category = EventCategory.SHOPPING,
        ),
        sample("vitamin", "Vitamin al", EventType.ROUTINE, today.atTime(8, 0), recurrence = RecurrenceRule.Daily),
        sample("report", "Haftalık raporu gönder", EventType.TASK, today.atTime(9, 30), isCompleted = true),
        sample(
            id = "team-meeting",
            title = "Ekip toplantısı",
            type = EventType.EVENT,
            start = today.atTime(14, 0),
            end = today.atTime(15, 0),
            description = "Yeni sürüm planı",
            reminderMinutesBefore = 15,
        ),
        sample("bill", "Elektrik faturasını öde", EventType.REMINDER, today.atTime(18, 0), reminderMinutesBefore = 0),
        sample(
            id = "workout",
            title = "Spor",
            type = EventType.ROUTINE,
            start = today.atTime(19, 0),
            end = today.atTime(20, 0),
            recurrence = RecurrenceRule.Weekly(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)),
            category = EventCategory.WORKOUT,
        ),
        sample(
            id = "dentist",
            title = "Dişçi randevusu",
            type = EventType.EVENT,
            start = tomorrow.atTime(10, 0),
            end = tomorrow.atTime(10, 45),
            reminderMinutesBefore = 60,
        ),
        sample("library", "Kütüphane kitaplarını iade et", EventType.TASK, start = null),
    )
}
