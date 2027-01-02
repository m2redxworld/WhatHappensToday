package com.m2redx.whtandroid.domain.suggestion

import com.m2redx.whtandroid.domain.model.BodyGoal
import com.m2redx.whtandroid.domain.model.DayRhythm
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.Pet
import com.m2redx.whtandroid.domain.model.PetKind
import com.m2redx.whtandroid.domain.model.RecurrenceRule
import com.m2redx.whtandroid.domain.model.WeightAim
import com.m2redx.whtandroid.domain.model.WeightEntry
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionsTest {

    private val zone = ZoneId.of("Europe/Istanbul")

    /** A Thursday. */
    private val today = LocalDate.of(2026, 12, 24)

    private fun occurrence(title: String, date: LocalDate, rule: String? = null, petId: String? = null): EventOccurrence {
        val start = date.atTime(18, 0).atZone(zone).toInstant()
        val event = Event(
            "$title-$date", title, null, EventType.TASK, start.toEpochMilli(), null, false, zone.id, rule, null, false,
            1, 1, petId = petId,
        )
        return EventOccurrence(event, date, date, start, null, isCompleted = false)
    }

    private fun source(vararg occurrences: EventOccurrence) = SuggestionSource(today, occurrences.toList())

    private fun times(suggestion: Suggestion) = suggestion.plans.map { it.time.toString() }

    @Test
    fun `nothing is known, nothing is suggested`() = assertEquals(emptyList<Suggestion>(), source().suggest())

    @Test
    fun `three weeks on the same day make a weekly habit`() {
        val weeks = List(3) { occurrence(if (it == 0) "spor " else "Spor", today.minusWeeks(it.toLong())) }
        val plan = source(*weeks.toTypedArray()).suggest().single().plans.single()
        assertEquals(RecurrenceRule.Weekly(setOf(DayOfWeek.THURSDAY)), plan.recurrence)
        assertEquals(LocalTime.of(18, 0), plan.time)

        assertTrue(source(*weeks.take(2).toTypedArray()).suggest().isEmpty())
        // Already on the plan every week.
        val repeating = occurrence("Spor", today.plusDays(1), rule = "FREQ=DAILY")
        assertTrue(source(*weeks.toTypedArray(), repeating).suggest().isEmpty())
    }

    @Test
    fun `five days of a week make a daily habit`() {
        val days = List(5) { occurrence("Kitap oku", today.minusDays(it.toLong())) }
        assertEquals(RecurrenceRule.Daily, source(*days.toTypedArray()).suggest().single().plans.single().recurrence)
    }

    @Test
    fun `the rhythm gives times`() {
        val rhythm = DayRhythm(
            wakeUp = LocalTime.of(7, 0),
            bedtime = LocalTime.of(0, 15),
            lunch = LocalTime.of(12, 30),
            waterGlasses = 8,
            medicines = listOf("Demir", "demir"),
        )
        val byKey = SuggestionSource(today, rhythm = rhythm).suggest().associate { it.key to times(it) }
        assertEquals(
            mapOf(
                // Also when bed is after midnight.
                "sleep" to listOf("23:45"),
                "morning" to listOf("07:15"),
                "meals" to listOf("12:30"),
                "water" to listOf("08:00", "12:45", "17:30", "22:15"),
                "medicine:demir" to listOf("09:00"),
            ),
            byKey,
        )
    }

    @Test
    fun `water needs a day to spread over`() {
        val rhythm = DayRhythm(LocalTime.of(7, 0), LocalTime.of(9, 0), waterGlasses = 8)
        assertTrue(SuggestionSource(today, rhythm = rhythm).suggest().none { it.key == "water" })
    }

    @Test
    fun `pets without care, late weighing and few steps are noticed`() {
        val steps = mapOf(1L to 3_000L, 2L to 4_000L, 3L to 7_000L).mapKeys { today.minusDays(it.key) }
        val source = SuggestionSource(
            today = today,
            occurrences = listOf(occurrence("Besleme", today, petId = "fed")),
            pets = listOf(Pet("fed", "Boncuk", PetKind.DOG), Pet("new", "Pamuk", PetKind.CAT)),
            weights = listOf(WeightEntry(today.minusDays(7), 70.0)),
            steps = steps + (today to 0L),
        )
        assertEquals(listOf("pet:new", "weight", "walk"), source.suggest().map { it.key })

        val fine = source.copy(
            pets = emptyList(),
            weights = listOf(WeightEntry(today.minusDays(6), 70.0)),
            steps = steps.mapValues { 5_000L },
        )
        assertTrue(fine.suggest().isEmpty())
    }

    @Test
    fun `workouts are for those with a goal, in their free time`() {
        val goal = BodyGoal(aim = WeightAim.LOSE)
        fun plans(rhythm: DayRhythm) = SuggestionSource(today, rhythm = rhythm, goal = goal).suggest()
            .single { it.key == "workout" }.plans.associate { it.recurrence to it.time }
        val tuesday = RecurrenceRule.Weekly(setOf(DayOfWeek.TUESDAY))
        val thursday = RecurrenceRule.Weekly(setOf(DayOfWeek.THURSDAY))
        val both = RecurrenceRule.Weekly(setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY))

        assertEquals(mapOf(both to LocalTime.of(18, 30)), plans(DayRhythm()))
        assertEquals(mapOf(both to LocalTime.of(20, 0)), plans(DayRhythm(dinner = LocalTime.of(19, 0))))
        val work = DayRhythm(
            workDays = setOf(DayOfWeek.TUESDAY), workStart = LocalTime.of(10, 0), workEnd = LocalTime.of(19, 30),
        )
        assertEquals(mapOf(tuesday to LocalTime.of(19, 30), thursday to LocalTime.of(18, 30)), plans(work))

        assertTrue(SuggestionSource(today).suggest().isEmpty())
    }

    @Test
    fun `starts with the next time that has not passed`() {
        val rhythm = DayRhythm(lunch = LocalTime.of(12, 30), dinner = LocalTime.of(19, 0))
        val meals = SuggestionSource(today, rhythm = rhythm).suggest().single()
        val events = meals.toEvents(today.atTime(15, 0).atZone(zone))
        assertEquals(listOf(today.plusDays(1), today), events.map { it.firstDate })
        assertEquals(listOf(0, 0), events.map { it.effectiveReminderMinutes })
        assertEquals(events.map { it.id }, meals.toEvents(today.atTime(16, 0).atZone(zone)).map { it.id })
    }
}
