package com.m2redx.whtandroid.domain.reminder

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.ReminderSettings
import com.m2redx.whtandroid.domain.plan.PlanReader
import com.m2redx.whtandroid.testing.FakeDeviceCalendarRepository
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeMedicineRepository
import com.m2redx.whtandroid.testing.FakeSettingsRepository
import com.m2redx.whtandroid.testing.FakeShoppingRepository
import com.m2redx.whtandroid.testing.FakeWorkoutRepository
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.TimeZone
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ReminderCoordinatorTest {

    private val today = LocalDate.of(2026, 12, 22)
    private val events = FakeEventRepository()
    private val settings = FakeSettingsRepository()
    private val medicines = FakeMedicineRepository()
    private val summaries = mutableListOf<MorningSummary>()
    private val shown = mutableListOf<String>()
    private val rung = mutableListOf<String>()
    private var rings = false
    private var alarm: Instant? = null
    private val clock = MutableClock(at(today.atTime(12, 0)))
    private val originalZone = TimeZone.getDefault()

    private val coordinator = ReminderCoordinator(
        eventRepository = events,
        settingsRepository = settings,
        scheduler = object : ReminderScheduler {
            override fun schedule(at: Instant, isAlarm: Boolean) {
                rings = isAlarm
                alarm = at
            }

            override fun cancel() {
                alarm = null
            }
        },
        notifier = object : ReminderNotifier {
            override fun show(occurrence: EventOccurrence, isAlarm: Boolean) {
                shown += occurrence.event.id
                if (isAlarm) rung += occurrence.event.id
            }

            override fun showSummary(summary: MorningSummary) {
                summaries += summary
            }

            override fun showExample() = Unit
        },
        history = object : ReminderHistory {
            private var last: Instant? = null
            private var summary: LocalDate? = null
            override suspend fun lastCheck() = last
            override suspend fun setLastCheck(at: Instant?) {
                last = at
            }

            override suspend fun lastSummary() = summary

            override suspend fun setLastSummary(day: LocalDate?) {
                summary = day
            }
        },
        medicineRepository = medicines,
        summaryReader = MorningSummaryReader(
            PlanReader(
                events, FakeDeviceCalendarRepository(), settings, FakeShoppingRepository(), FakeWorkoutRepository(), medicines,
            ),
            medicines,
        ),
        clock = clock,
    )

    @Before
    fun setUp() = TimeZone.setDefault(TimeZone.getTimeZone(ISTANBUL))

    @After
    fun tearDown() = TimeZone.setDefault(originalZone)

    @Test
    fun `each reminder is shown once, at its time, and the next one is scheduled`() = runTest {
        events.events.value = listOf(
            event("meeting", today.atTime(14, 0), minutesBefore = 15),
            event("call", today.atTime(16, 0), minutesBefore = 0),
            event("silent", today.atTime(13, 0), minutesBefore = null),
        )
        coordinator.refresh()
        assertEquals(at(today.atTime(13, 45)), alarm)

        clock.now = at(today.atTime(13, 45))
        coordinator.refresh()
        coordinator.refresh()

        assertEquals(listOf("meeting"), shown)
        assertEquals(at(today.atTime(16, 0)), alarm)
    }

    @Test
    fun `events ring as the settings say unless they say otherwise`() = runTest {
        settings.reminders.value = ReminderSettings(isAlarm = false)
        events.events.value = listOf(
            event("quiet", today.atTime(13, 0), minutesBefore = 0),
            event("loud", today.atTime(14, 0), minutesBefore = 0).copy(ringsAsAlarm = true),
        )
        coordinator.refresh()
        assertEquals(false, rings)

        clock.now = at(today.atTime(13, 0))
        coordinator.refresh()
        assertEquals(true, rings)

        clock.now = at(today.atTime(14, 0))
        coordinator.refresh()
        assertEquals(listOf("quiet", "loud"), shown)
        assertEquals(listOf("loud"), rung)

        // Nothing is near, so waking up in a week is only a check.
        assertEquals(false, rings)
    }

    @Test
    fun `completed events are not reminded about`() = runTest {
        events.events.value = listOf(event("done", today.atTime(14, 0), minutesBefore = 0).copy(isCompleted = true))
        coordinator.refresh()

        clock.now = at(today.atTime(14, 0))
        coordinator.refresh()

        assertTrue(shown.isEmpty())
    }

    @Test
    fun `reminders missed while the phone was off are shown for a day`() = runTest {
        events.events.value = listOf(
            event("too old", today.atTime(13, 0), minutesBefore = 0),
            event("missed", today.plusDays(2).atTime(8, 0), minutesBefore = 0),
        )
        coordinator.refresh()

        clock.now = at(today.plusDays(2).atTime(10, 0))
        coordinator.refresh()

        assertEquals(listOf("missed"), shown)
    }

    @Test
    fun `an event added after its reminder time stays quiet`() = runTest {
        coordinator.refresh()
        clock.now = at(today.atTime(12, 10))
        events.events.value = listOf(
            event("soon", today.atTime(12, 20), minutesBefore = 15).copy(updatedAt = clock.millis()),
        )

        coordinator.refresh()

        assertTrue(shown.isEmpty())
    }

    @Test
    fun `all-day events are reminded at nine, and type reminder needs no setting`() = runTest {
        events.events.value = listOf(
            event("bill", today.plusDays(1).atStartOfDay(), minutesBefore = null)
                .copy(type = EventType.REMINDER, isAllDay = true),
        )

        coordinator.refresh()

        assertEquals(at(today.plusDays(1).atTime(9, 0)), alarm)
    }

    @Test
    fun `looks again within a week when nothing is near`() = runTest {
        events.events.value = listOf(event("far", today.plusDays(60).atTime(9, 0), minutesBefore = 0))

        coordinator.refresh()

        assertEquals(clock.now + Duration.ofDays(7), alarm)
    }

    @Test
    fun `turning reminders off cancels them, and on again does not bring back old ones`() = runTest {
        events.events.value = listOf(event("a", today.atTime(13, 0), minutesBefore = 0))
        coordinator.refresh()

        settings.reminders.value = ReminderSettings(isEnabled = false)
        coordinator.refresh()
        assertNull(alarm)

        clock.now = at(today.atTime(15, 0))
        settings.reminders.value = ReminderSettings(isEnabled = true)
        coordinator.refresh()
        assertTrue(shown.isEmpty())
    }

    @Test
    fun `the day is summed up once, at the chosen time, also without reminders`() = runTest {
        val tomorrow = today.plusDays(1)
        events.events.value = listOf(
            event("left over", today.atTime(18, 0), minutesBefore = null),
            event("meeting", tomorrow.atTime(9, 30), minutesBefore = null),
            event("done", tomorrow.atTime(10, 0), minutesBefore = null).copy(isCompleted = true),
            event(CycleReminder.EVENT_ID, tomorrow.atTime(8, 30), minutesBefore = null),
        )
        settings.reminders.value = ReminderSettings(isEnabled = false, summaryAt = LocalTime.of(8, 0))

        // Switched on in the afternoon, so the first one is tomorrow's.
        coordinator.refresh()
        assertTrue(summaries.isEmpty())
        assertEquals(at(tomorrow.atTime(8, 0)), alarm)

        clock.now = at(tomorrow.atTime(8, 0))
        repeat(2) { coordinator.refresh() }
        val summary = summaries.single()
        assertEquals(1, summary.plans)
        assertEquals("meeting", summary.next?.event?.id)
        assertEquals(1, summary.leftovers)
        assertEquals(at(tomorrow.plusDays(1).atTime(8, 0)), alarm)
    }

    @Test
    fun `an empty day and a late start of the phone bring no summary`() = runTest {
        settings.reminders.value = ReminderSettings(summaryAt = LocalTime.of(8, 0))
        coordinator.refresh()
        clock.now = at(today.plusDays(1).atTime(8, 0))
        coordinator.refresh()

        events.events.value = listOf(event("a", today.plusDays(2).atTime(20, 0), minutesBefore = null))
        clock.now = at(today.plusDays(2).atTime(13, 0))
        coordinator.refresh()

        assertTrue(summaries.isEmpty())
    }

    @Test
    fun `a summary set for later the same day still comes, and changing the time does not repeat it`() = runTest {
        events.events.value = listOf(event("a", today.atTime(20, 0), minutesBefore = null))
        settings.reminders.value = ReminderSettings(summaryAt = LocalTime.of(12, 30))
        coordinator.refresh()
        clock.now = at(today.atTime(12, 30))
        coordinator.refresh()
        assertEquals(1, summaries.size)

        settings.reminders.value = ReminderSettings(summaryAt = LocalTime.of(12, 10))
        coordinator.refresh()
        assertEquals(1, summaries.size)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `changing an event moves the alarm`() = runTest {
        val event = event("a", today.atTime(14, 0), minutesBefore = 0)
        events.events.value = listOf(event)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { coordinator.followChanges() }
        assertEquals(at(today.atTime(14, 0)), alarm)

        events.saveEvent(event.copy(reminderMinutesBefore = 30))

        assertEquals(at(today.atTime(13, 30)), alarm)
    }

    private fun at(time: LocalDateTime): Instant = time.atZone(ISTANBUL).toInstant()

    private fun event(id: String, start: LocalDateTime, minutesBefore: Int?) = Event(
        id = id,
        title = id,
        description = null,
        type = EventType.TASK,
        startAt = at(start).toEpochMilli(),
        endAt = null,
        isAllDay = false,
        timezone = ISTANBUL.id,
        recurrenceRule = null,
        reminderMinutesBefore = minutesBefore,
        isCompleted = false,
        createdAt = 0,
        updatedAt = 0,
    )

    private class MutableClock(var now: Instant) : Clock() {
        override fun instant() = now
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId) = fixed(now, zone)
    }

    private companion object {
        val ISTANBUL: ZoneId = ZoneId.of("Europe/Istanbul")
    }
}
