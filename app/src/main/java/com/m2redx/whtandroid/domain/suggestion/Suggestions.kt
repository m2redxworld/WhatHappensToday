package com.m2redx.whtandroid.domain.suggestion

import com.m2redx.whtandroid.domain.model.BodyGoal
import com.m2redx.whtandroid.domain.model.DayRhythm
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.Pet
import com.m2redx.whtandroid.domain.model.RecurrenceRule
import com.m2redx.whtandroid.domain.model.WeightEntry
import com.m2redx.whtandroid.domain.nameKey
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.UUID

/** Why something is suggested. */
enum class SuggestionReason { HABIT, SLEEP, MORNING, MEALS, WATER, MEDICINE, WEIGHT, WALK, WORKOUT, PET }

/** One event that would be added. */
data class SuggestedPlan(
    val title: String,
    val time: LocalTime,
    val recurrence: RecurrenceRule,
    val type: EventType = EventType.ROUTINE,
    val category: EventCategory = EventCategory.GENERAL,
    val petId: String? = null,
)

/** @property key stays the same for as long as it is about the same thing, so that an answer can be remembered. */
data class Suggestion(val key: String, val reason: SuggestionReason, val title: String, val plans: List<SuggestedPlan>) {

    /** The IDs follow from the key, so that adding twice makes no doubles. Each reminds at its start. */
    fun toEvents(now: ZonedDateTime): List<Event> = plans.mapIndexed { index, plan ->
        val firstDay = generateSequence(now.toLocalDate()) { it.plusDays(1) }
            .first { plan.recurrence.matches(it) && it.atTime(plan.time) > now.toLocalDateTime() }
        val millis = now.toInstant().toEpochMilli()
        Event(
            id = UUID.nameUUIDFromBytes("$key#$index".toByteArray()).toString(),
            title = plan.title,
            description = null,
            type = plan.type,
            startAt = firstDay.atTime(plan.time).atZone(now.zone).toInstant().toEpochMilli(),
            endAt = null,
            isAllDay = false,
            timezone = now.zone.id,
            recurrenceRule = plan.recurrence.toRRule(),
            reminderMinutesBefore = 0,
            isCompleted = false,
            createdAt = millis,
            updatedAt = millis,
            category = plan.category,
            petId = plan.petId,
            // Several gentle nudges a day must not ring each time.
            ringsAsAlarm = if (reason in Ringing) null else false,
        )
    }
}

/**
 * What the suggestions are drawn from.
 *
 * @property occurrences from [HABIT_DAYS] ago until a week from now.
 * @property steps by day; empty when they cannot be read.
 */
data class SuggestionSource(
    val today: LocalDate,
    val occurrences: List<EventOccurrence> = emptyList(),
    val rhythm: DayRhythm = DayRhythm(),
    val pets: List<Pet> = emptyList(),
    val weights: List<WeightEntry> = emptyList(),
    val steps: Map<LocalDate, Long> = emptyMap(),
    val goal: BodyGoal = BodyGoal(),
)

const val HABIT_DAYS = 28L

/** Plain rules, nothing that learns. Leaves out what already repeats on the plan. */
fun SuggestionSource.suggest(): List<Suggestion> {
    val repeating = occurrences.filter { it.event.recurrence != null }.map { nameKey(it.event.title) }.toSet()
    return (habits() + listOfNotNull(sleep(), morning(), meals(), water()) + medicines() + newPets() +
        listOfNotNull(weighing(), walks(), workouts()))
        .filter { suggestion -> suggestion.plans.none { nameKey(it.title) in repeating } }
}

/** Something written down by hand on the same weekdays, three weeks out of four, or nearly every day of a week. */
private fun SuggestionSource.habits(): List<Suggestion> = occurrences
    .filter { it.event.recurrence == null && it.meeting == null && it.startAt != null && it.date <= today }
    .filter { it.date > today.minusDays(HABIT_DAYS) }
    .groupBy { nameKey(it.event.title) }
    .mapNotNull { (name, all) ->
        val dates = all.map { it.date }.toSet()
        val weekdays = dates.groupBy { it.dayOfWeek }.filterValues { it.size >= HABIT_WEEKS }.keys
        val rule = when {
            dates.count { it > today.minusDays(7) } >= HABIT_DAYS_IN_WEEK -> RecurrenceRule.Daily
            weekdays.isNotEmpty() -> RecurrenceRule.Weekly(weekdays)
            else -> return@mapNotNull null
        }
        val latest = all.maxBy { it.startAt!! }
        val event = latest.event
        val time = latest.startAt!!.atZone(ZoneId.of(event.timezone)).toLocalTime()
        val plan = SuggestedPlan(event.title, time, rule, event.type, event.category, event.petId)
        Suggestion("habit:$name", SuggestionReason.HABIT, event.title, listOf(plan))
    }

private fun SuggestionSource.sleep(): Suggestion? = rhythm.bedtime?.let {
    daily("sleep", SuggestionReason.SLEEP, "Uykuya hazırlan", listOf("Uykuya hazırlan" to it.minusMinutes(30)))
}

private fun SuggestionSource.morning(): Suggestion? = rhythm.wakeUp?.let {
    daily("morning", SuggestionReason.MORNING, "Günün planına bak", listOf("Günün planına bak" to it.plusMinutes(15)))
}

private fun SuggestionSource.meals(): Suggestion? = listOfNotNull(
    rhythm.breakfast?.let { "Kahvaltı" to it },
    rhythm.lunch?.let { "Öğle yemeği" to it },
    rhythm.dinner?.let { "Akşam yemeği" to it },
).takeIf { it.isNotEmpty() }?.let { daily("meals", SuggestionReason.MEALS, "Öğünler", it) }

/** Two glasses at a time, spread from an hour after waking up until two hours before bed. */
private fun SuggestionSource.water(): Suggestion? {
    val times = ((rhythm.waterGlasses ?: return null) + 1) / GLASSES_AT_ONCE
    val wakeUp = rhythm.wakeUp ?: LocalTime.of(8, 0)
    val awake = Duration.between(wakeUp, rhythm.bedtime ?: LocalTime.of(23, 0)).toMinutes().mod(MINUTES_IN_DAY)
    // Barely awake: nothing to spread over.
    val span = awake - 180
    if (times < 1 || span < times * 30L) return null
    val plans = List(times) { index ->
        val offset = if (times == 1) 0 else span * index / (times - 1)
        "Su iç ($GLASSES_AT_ONCE bardak)" to wakeUp.plusMinutes(60 + offset / 15 * 15)
    }
    return daily("water", SuggestionReason.WATER, "Su iç", plans)
}

private fun SuggestionSource.medicines(): List<Suggestion> = rhythm.medicines.distinctBy(::nameKey).map {
    daily("medicine:${nameKey(it)}", SuggestionReason.MEDICINE, it, listOf(it to (rhythm.breakfast ?: LocalTime.of(9, 0))))
}

private fun SuggestionSource.newPets(): List<Suggestion> {
    val caredFor = occurrences.mapNotNull { it.event.petId }.toSet()
    return pets.filter { it.id !in caredFor }.map { pet ->
        val title = "Besleme · ${pet.name}"
        val time = rhythm.breakfast ?: LocalTime.of(8, 0)
        val plan = SuggestedPlan(title, time, RecurrenceRule.Daily, petId = pet.id)
        Suggestion("pet:${pet.id}", SuggestionReason.PET, title, listOf(plan))
    }
}

/** For those who started to follow their weight and have not weighed themselves for a week. */
private fun SuggestionSource.weighing(): Suggestion? {
    val last = weights.lastOrNull()?.date ?: return null
    if (ChronoUnit.DAYS.between(last, today) < 7) return null
    val time = rhythm.wakeUp?.plusMinutes(15) ?: LocalTime.of(8, 0)
    val plan = SuggestedPlan("Tartıl", time, RecurrenceRule.Weekly(setOf(last.dayOfWeek)))
    return Suggestion("weight", SuggestionReason.WEIGHT, plan.title, listOf(plan))
}

/** Today is left out, since it is not over. */
private fun SuggestionSource.walks(): Suggestion? {
    val week = steps.filterKeys { it >= today.minusDays(7) && it < today }.values
    if (week.size < 3 || week.average() >= FEW_STEPS) return null
    val plans = inFreeTime("Yürüyüş", EventCategory.GENERAL, DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
    return Suggestion("walk", SuggestionReason.WALK, "Yürüyüş", plans)
}

/** For those with a goal and no workouts of their own yet. */
private fun SuggestionSource.workouts(): Suggestion? {
    if (goal.aim == null || occurrences.any { it.event.category == EventCategory.WORKOUT }) return null
    val plans = inFreeTime("Spor", EventCategory.WORKOUT, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY)
    return Suggestion("workout", SuggestionReason.WORKOUT, "Spor", plans)
}

/** One plan for all [days] with the same free time. */
private fun SuggestionSource.inFreeTime(title: String, category: EventCategory, vararg days: DayOfWeek) =
    days.groupBy { rhythm.timeToMove(it) }.map { (time, sameDays) ->
        SuggestedPlan(title, time, RecurrenceRule.Weekly(sameDays.toSet()), category = category)
    }

/** In the early evening, after work and not around dinner. */
private fun DayRhythm.timeToMove(day: DayOfWeek): LocalTime {
    val evening = freeTime(day, LocalTime.of(18, 30))
    val untilDinner = dinner?.let { Duration.between(evening, it).toMinutes() } ?: return evening
    if (untilDinner !in -60 + 1..<60) return evening
    val afterDinner = dinner.plusMinutes(60)
    // Too late for that; then the meal has to move a little.
    return if (afterDinner > LATEST_TO_MOVE || afterDinner < dinner) evening else afterDinner
}

private fun daily(key: String, reason: SuggestionReason, title: String, plans: List<Pair<String, LocalTime>>) =
    Suggestion(key, reason, title, plans.map { (name, time) -> SuggestedPlan(name, time, RecurrenceRule.Daily) })

private val Ringing = setOf(SuggestionReason.HABIT, SuggestionReason.MEDICINE, SuggestionReason.PET)
private val LATEST_TO_MOVE = LocalTime.of(21, 0)
private const val HABIT_WEEKS = 3
private const val HABIT_DAYS_IN_WEEK = 5
private const val GLASSES_AT_ONCE = 2
private const val MINUTES_IN_DAY = 24 * 60L
private const val FEW_STEPS = 5_000
