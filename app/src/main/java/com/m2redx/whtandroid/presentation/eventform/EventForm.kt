package com.m2redx.whtandroid.presentation.eventform

import com.m2redx.whtandroid.core.time.TurkishLocale
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.PetCare
import com.m2redx.whtandroid.domain.model.RecurrenceRule
import com.m2redx.whtandroid.domain.reminder.AllDayReminderTime
import com.m2redx.whtandroid.domain.speech.SpokenPlan
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

enum class Repeat { NONE, DAILY, WEEKLY, MONTHLY, YEARLY }

/** What the user picked; null minutes is a deliberate "no reminder". */
data class ReminderChoice(val minutesBefore: Int?)

/**
 * What the user is filling in. The functions keep the fields consistent with each other.
 *
 * @property date null only for tasks without a date.
 * @property startTime null for all-day events.
 * @property endTime at or before [startTime] means the event ends the next day.
 * @property weekDays used when [repeat] is weekly; never empty then.
 * @property dayOfMonth used when [repeat] is monthly or yearly; never null then. Usually that of [date], which is
 *   earlier when it falls in a month that is too short.
 * @property reminderChoice null until the user picks one, so the suggestion can still follow the other fields.
 * @property defaultReminder suggested for events with a start time.
 * @property ringsChoice whether the reminder is an alarm; null until the user picks, and follows [defaultRings].
 * @property petId the pet it takes care of, if any.
 * @property zone all dates and times are in this zone. Existing events keep the one they were planned in.
 */
data class EventForm(
    val title: String,
    val description: String = "",
    val type: EventType = EventType.TASK,
    val category: EventCategory = EventCategory.GENERAL,
    val date: LocalDate?,
    val startTime: LocalTime? = null,
    val endTime: LocalTime? = null,
    val repeat: Repeat = Repeat.NONE,
    val weekDays: Set<DayOfWeek> = emptySet(),
    val dayOfMonth: Int? = null,
    val reminderChoice: ReminderChoice? = null,
    val defaultReminder: Int? = null,
    val petId: String? = null,
    val ringsChoice: Boolean? = null,
    val defaultRings: Boolean = true,
    val zone: ZoneId,
) {
    val canSave: Boolean get() = title.isNotBlank()

    val recurrence: RecurrenceRule?
        get() = when (repeat) {
            Repeat.NONE -> null
            Repeat.DAILY -> RecurrenceRule.Daily
            Repeat.WEEKLY -> RecurrenceRule.Weekly(weekDays)
            Repeat.MONTHLY -> dayOfMonth?.let(RecurrenceRule::Monthly)
            Repeat.YEARLY -> dayOfMonth?.let { day -> date?.let { RecurrenceRule.Yearly(it.month, day) } }
        }

    /** The first day it takes place. A weekly plan can start on a day that is not one of its weekdays. */
    val firstDate: LocalDate?
        get() {
            val rule = recurrence ?: return date
            return date?.let(rule::firstFrom)
        }

    /** Leaves out the settings it follows, which arrive after the form is shown. */
    fun hasSameContentAs(other: EventForm): Boolean =
        this == other.copy(defaultReminder = defaultReminder, defaultRings = defaultRings)

    /** Minutes before the start, or before [AllDayReminderTime]. Null for no reminder. */
    val reminder: Int?
        get() {
            val isAllDay = startTime == null
            val minutes = when {
                date == null -> return null
                reminderChoice != null -> reminderChoice.minutesBefore
                isAllDay -> null
                else -> defaultReminder
            }
            return when {
                // An entry of this type without a reminder would make no sense.
                minutes == null -> if (type == EventType.REMINDER) 0 else null
                // All-day events are reminded on the day itself or whole days earlier.
                isAllDay -> minutes - minutes % MINUTES_PER_DAY
                else -> minutes
            }
        }

    val rings: Boolean get() = ringsChoice ?: defaultRings

    /** The first time a reminder is due. */
    val reminderAt: ZonedDateTime?
        get() {
            val minutes = reminder ?: return null
            return date?.atTime(startTime ?: AllDayReminderTime)?.atZone(zone)?.minusMinutes(minutes.toLong())
        }

    val endsNextDay: Boolean get() = startTime != null && endTime != null && endTime <= startTime

    /** Only tasks can go without a date, so other types fall back to [today]. */
    fun withType(type: EventType, today: LocalDate) =
        copy(type = type, date = if (type == EventType.TASK) date else date ?: today)

    fun withDate(date: LocalDate?): EventForm = when {
        date == null -> copy(
            date = null,
            startTime = null,
            endTime = null,
            repeat = Repeat.NONE,
            weekDays = emptySet(),
            dayOfMonth = null,
        )
        // Confirming the same day must not turn the 31st into the 28th.
        date == this.date -> this
        dayOfMonth != null -> copy(date = date, dayOfMonth = date.dayOfMonth)
        // A single weekday came from the date, so it moves along; a longer choice was deliberate.
        weekDays == setOfNotNull(this.date?.dayOfWeek) && repeat == Repeat.WEEKLY ->
            copy(date = date, weekDays = setOf(date.dayOfWeek))
        else -> copy(date = date)
    }

    /** Moves the end along, so the event keeps its length. */
    fun withStartTime(time: LocalTime?): EventForm {
        val end = if (time != null && startTime != null) endTime?.plus(Duration.between(startTime, time)) else null
        return copy(startTime = time, endTime = end)
    }

    fun withRepeat(repeat: Repeat) = copy(
        repeat = repeat,
        weekDays = if (repeat == Repeat.WEEKLY) weekDays.ifEmpty { setOfNotNull(date?.dayOfWeek) } else emptySet(),
        // Not taken over from the other one: a yearly plan is about the date itself.
        dayOfMonth = if (repeat == Repeat.MONTHLY || repeat == Repeat.YEARLY) date?.dayOfMonth else null,
    )

    /** Does nothing when [day] is the only one left. */
    fun withWeekDayToggled(day: DayOfWeek): EventForm {
        val days = if (day in weekDays) weekDays - day else weekDays + day
        return if (days.isEmpty()) this else copy(weekDays = days)
    }

    /** @param existing the event being edited, or null to create one with [newId]. */
    fun toEvent(existing: Event?, newId: String, now: Instant): Event {
        val start = date?.atTime(startTime ?: LocalTime.MIN)?.atZone(zone)
        val end = endTime?.let { date?.plusDays(if (endsNextDay) 1 else 0)?.atTime(it)?.atZone(zone) }
        val rule = recurrence
        return Event(
            id = existing?.id ?: newId,
            title = title.trim(),
            description = description.trim().ifEmpty { null },
            type = type,
            startAt = start?.toInstant()?.toEpochMilli(),
            endAt = end?.toInstant()?.toEpochMilli(),
            isAllDay = date != null && startTime == null,
            timezone = zone.id,
            recurrenceRule = rule?.toRRule(),
            reminderMinutesBefore = reminder,
            isCompleted = existing?.isCompleted == true && type.isCompletable && rule == null,
            createdAt = existing?.createdAt ?: now.toEpochMilli(),
            updatedAt = now.toEpochMilli(),
            category = category,
            petId = petId,
            medicineId = existing?.medicineId,
            ringsAsAlarm = ringsChoice,
        )
    }
}

fun Event.toForm(): EventForm {
    val zone = ZoneId.of(timezone)
    val start = startAt?.let { Instant.ofEpochMilli(it).atZone(zone) }
    val rule = recurrence
    return EventForm(
        title = title,
        description = description.orEmpty(),
        type = type,
        category = category,
        date = start?.toLocalDate(),
        startTime = start?.toLocalTime()?.takeUnless { isAllDay },
        endTime = endAt?.takeUnless { isAllDay }?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalTime() },
        repeat = rule.toRepeat(),
        weekDays = (rule as? RecurrenceRule.Weekly)?.days.orEmpty(),
        dayOfMonth = rule.dayOfMonth,
        reminderChoice = ReminderChoice(effectiveReminderMinutes),
        petId = petId,
        ringsChoice = ringsAsAlarm,
        zone = zone,
    )
}

private fun RecurrenceRule?.toRepeat() = when (this) {
    null -> Repeat.NONE
    RecurrenceRule.Daily -> Repeat.DAILY
    is RecurrenceRule.Weekly -> Repeat.WEEKLY
    is RecurrenceRule.Monthly -> Repeat.MONTHLY
    is RecurrenceRule.Yearly -> Repeat.YEARLY
}

private val RecurrenceRule?.dayOfMonth: Int?
    get() = when (this) {
        is RecurrenceRule.Monthly -> day
        is RecurrenceRule.Yearly -> day
        else -> null
    }

/** A usual schedule for the care of a pet. Only a suggestion, like the category. */
fun EventForm.withScheduleFor(care: PetCare): EventForm {
    val (time, repeat) = when (care) {
        PetCare.FEED, PetCare.WATER -> LocalTime.of(8, 0) to Repeat.DAILY
        PetCare.WALK -> LocalTime.of(19, 0) to Repeat.DAILY
        PetCare.LITTER -> LocalTime.of(20, 0) to Repeat.DAILY
        PetCare.MEDICINE -> LocalTime.of(9, 0) to Repeat.DAILY
        PetCare.CLEAN, PetCare.BRUSH -> LocalTime.of(11, 0) to Repeat.WEEKLY
        PetCare.VET -> LocalTime.of(10, 0) to Repeat.NONE
    }
    val type = if (repeat == Repeat.NONE) EventType.EVENT else EventType.ROUTINE
    return copy(type = type).withStartTime(time).withRepeat(repeat)
}

/** Fills in what was understood; the rest stays as it is. */
fun EventForm.withSchedule(spoken: SpokenPlan): EventForm {
    val rule = spoken.recurrence
    return copy(
        type = if (rule == null) type else EventType.ROUTINE,
        date = spoken.date ?: date,
        startTime = spoken.start,
        endTime = spoken.end,
        repeat = rule.toRepeat(),
        weekDays = (rule as? RecurrenceRule.Weekly)?.days.orEmpty(),
        dayOfMonth = rule.dayOfMonth,
    )
}

/** Recognises the subject by the title. Only a suggestion: the user sees it in the form and can change it. */
fun suggestCategory(title: String): EventCategory {
    val lowercase = title.lowercase(TurkishLocale)
    return when {
        ShoppingWord.containsMatchIn(lowercase) -> EventCategory.SHOPPING
        WorkoutWord.containsMatchIn(lowercase) -> EventCategory.WORKOUT
        else -> EventCategory.GENERAL
    }
}

/** With any ending, such as "marketten", but not "marketing" or the town of Manavgat. */
private val ShoppingWord =
    Regex("""(?<!\p{L})(?:(?:s[üu]per)?market(?!ing)|al[ıi][şs]veri[şs]|manav(?!gat)|bakkal)""")

/** Not "sporcu" (athlete) or "koşul" (condition). */
private val WorkoutWord =
    Regex("""(?<!\p{L})(?:spor(?!cu|adik)|antrenman|idman|fitness|gym|ko[şs]u(?!l|ş)|y[üu]zme|yoga|pilates)""")

private const val MINUTES_PER_DAY = 24 * 60
