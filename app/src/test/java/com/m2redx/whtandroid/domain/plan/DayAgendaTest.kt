package com.m2redx.whtandroid.domain.plan

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.reminder.CycleReminder
import com.m2redx.whtandroid.testing.FakeCurrentTime
import com.m2redx.whtandroid.testing.FakeDeviceCalendarRepository
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeMedicineRepository
import com.m2redx.whtandroid.testing.FakeSettingsRepository
import com.m2redx.whtandroid.testing.FakeShoppingRepository
import com.m2redx.whtandroid.testing.FakeWorkoutRepository
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DayAgendaTest {

    private val zone = ZoneId.of("Europe/Istanbul")
    private val today = LocalDate.of(2026, 12, 26)

    private fun event(title: String, start: String?, end: String? = null, type: EventType = EventType.TASK, id: String = title) = Event(
        id = id,
        title = title,
        description = null,
        type = type,
        startAt = instant(start ?: "00:00").toEpochMilli(),
        endAt = end?.let { instant(it).toEpochMilli() },
        isAllDay = start == null,
        timezone = zone.id,
        recurrenceRule = null,
        reminderMinutesBefore = null,
        isCompleted = false,
        createdAt = 0,
        updatedAt = 0,
    )

    private fun instant(time: String) = today.atTime(LocalTime.parse(time)).atZone(zone).toInstant()

    private fun occurrence(event: Event, isCompleted: Boolean = false) = EventOccurrence(
        event = event,
        date = today,
        scheduledDate = today,
        startAt = event.startAt?.takeUnless { event.isAllDay }?.let(Instant::ofEpochMilli),
        endAt = event.endAt?.let(Instant::ofEpochMilli),
        isCompleted = isCompleted,
    )

    private fun agenda(now: String, vararg occurrences: EventOccurrence) =
        agendaOf(today, occurrences.toList(), instant(now).atZone(zone))

    @Test
    fun `open tasks stay and meetings go once they are over`() {
        val day = arrayOf(
            occurrence(event("Tüm gün", start = null)),
            occurrence(event("Vitamin", "08:00"), isCompleted = true),
            occurrence(event("Fatura", "09:00")),
            occurrence(event("Toplantı", "10:00", "11:00", EventType.EVENT)),
            occurrence(event("Spor", "18:00")),
            occurrence(event("Yemek", "20:00")),
        )

        val during = agenda("10:30", *day)
        assertEquals("Spor", during.next?.event?.title)
        assertEquals(listOf("Tüm gün", "Fatura", "Toplantı", "Yemek"), during.others.map { it.event.title })
        assertEquals(1 to 5, during.completed to during.completable)
        assertEquals(instant("11:00"), during.changesAt)

        val after = agenda("11:00", *day)
        assertEquals(listOf("Tüm gün", "Fatura", "Yemek"), after.others.map { it.event.title })
        assertEquals(instant("18:00"), after.changesAt)
    }

    @Test
    fun `without anything ahead it changes at midnight`() {
        val agenda = agenda("21:00", occurrence(event("Fatura", "09:00")))
        assertNull(agenda.next)
        assertEquals(listOf("Fatura"), agenda.others.map { it.event.title })
        assertEquals(today.plusDays(1).atStartOfDay(zone).toInstant(), agenda.changesAt)
    }

    @Test
    fun `another day has no next one and changes at midnight`() {
        val task = occurrence(event("Fatura", "09:00"))
        listOf(-1L, 1L).forEach { days ->
            val now = instant("08:00").atZone(zone).plusDays(days)
            val agenda = agendaOf(today, listOf(task), now)
            assertNull(agenda.next)
            assertEquals(listOf(task), agenda.others)
            assertEquals(now.toLocalDate().plusDays(1).atStartOfDay(zone).toInstant(), agenda.changesAt)
        }
    }

    @Test
    fun `what is planned every day does not make a day special`() {
        val vitamin = event("Vitamin", "08:00", type = EventType.ROUTINE).copy(recurrenceRule = "FREQ=DAILY")
        val sport = event("Spor", "18:00", type = EventType.ROUTINE).copy(recurrenceRule = "FREQ=WEEKLY;BYDAY=SA")

        val ordinary = agenda("07:00", occurrence(vitamin))
        assertEquals(1 to false, ordinary.count to ordinary.isSpecial)
        assertEquals("Vitamin", ordinary.next?.event?.title)
        assertEquals(true, agenda("07:00", occurrence(vitamin), occurrence(sport)).isSpecial)
        assertEquals(true, agenda("07:00", occurrence(vitamin), occurrence(event("Fatura", "09:00"))).isSpecial)
        assertEquals(false, agenda("07:00").isSpecial)
        val everyWeekday = vitamin.copy(recurrenceRule = "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR,SA,SU")
        assertEquals(false, agenda("07:00", occurrence(everyWeekday)).isSpecial)
    }

    @Test
    fun `the cycle is not shown`() {
        val agenda = agenda("08:00", occurrence(event("Döngü hatırlatması", null, type = EventType.REMINDER, id = CycleReminder.EVENT_ID)))
        assertEquals(emptyList<EventOccurrence>(), agenda.others)
        assertEquals(0, agenda.completable)
        assertEquals(false, agenda.isSpecial)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `it follows the plan and the time but does not repeat itself`() = runTest {
        val events = FakeEventRepository()
        val time = FakeCurrentTime(instant("08:00").atZone(zone))
        val planReader = PlanReader(
            events, FakeDeviceCalendarRepository(), FakeSettingsRepository(), FakeShoppingRepository(), FakeWorkoutRepository(),
            FakeMedicineRepository(),
        )
        val months = mutableListOf<MonthAgenda>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { DayAgendaReader(planReader, time).observe().toList(months) }

        events.events.value = listOf(event("Spor", "18:00"))
        time.minutes.value = instant("08:01").atZone(zone)
        time.minutes.value = instant("18:00").atZone(zone)
        time.minutes.value = instant("18:00").atZone(zone).plusDays(1)

        val seen = months.map { it.days.getValue(it.today) }
        assertEquals(listOf(null, "Spor", null, null), seen.map { it.next?.event?.title })
        assertEquals(listOf(0, 0, 1, 0), seen.map { it.others.size })
        assertEquals(today.plusDays(1), seen.last().date)

        // December 2026 starts on a Tuesday and ends on a Thursday.
        val last = months.last()
        assertEquals(listOf(LocalDate.of(2026, 11, 30), LocalDate.of(2027, 1, 3)), listOf(last.days.keys.first(), last.days.keys.last()))
        assertEquals(List(5) { 7 }, last.weeks.map { it.size })
        assertEquals(listOf(today), last.days.values.filter { it.count > 0 }.map { it.date })
        assertEquals(today.plusDays(2).atStartOfDay(zone).toInstant(), last.changesAt)
    }
}
