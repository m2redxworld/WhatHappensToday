package com.m2redx.whtandroid.presentation.eventform

import com.m2redx.whtandroid.domain.model.DayRhythm
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.ReminderSettings
import com.m2redx.whtandroid.presentation.navigation.EventFormRoute
import com.m2redx.whtandroid.presentation.notice.Notice
import com.m2redx.whtandroid.presentation.notice.NoticeViewModel
import com.m2redx.whtandroid.testing.FakeEventRepository
import com.m2redx.whtandroid.testing.FakeSettingsRepository
import com.m2redx.whtandroid.testing.FakeSuggestionRepository
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EventFormViewModelTest {

    private val repository = FakeEventRepository()
    private val settings = FakeSettingsRepository()
    private val suggestions = FakeSuggestionRepository()
    private val clock = Clock.fixed(Instant.parse("2026-12-22T14:05:00Z"), ZoneOffset.UTC)
    private val originalZone = TimeZone.getDefault()

    @Before
    fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone(ZoneId.of("Europe/Istanbul")))
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        TimeZone.setDefault(originalZone)
    }

    @Test
    fun `new event starts from the captured text, capitalised in Turkish`() {
        val viewModel = viewModel(EventFormRoute(title = "ilaç al"))

        assertEquals("İlaç al", viewModel.uiState.value.form?.title)
    }

    @Test
    fun `new event is for the day it was opened from, or else today`() {
        val friday = LocalDate.of(2026, 12, 25)

        assertEquals(friday, viewModel(EventFormRoute(title = "a", epochDay = friday.toEpochDay())).uiState.value.form?.date)
        assertEquals(LocalDate.of(2026, 12, 22), viewModel(EventFormRoute(title = "a")).uiState.value.form?.date)
    }

    @Test
    fun `day, time and repetition are taken from what was said`() {
        val once = viewModel(EventFormRoute(title = "yarın 18:00'de spor", isSpoken = true)).uiState.value.form!!
        assertEquals("Spor", once.title)
        assertEquals(LocalDate.of(2026, 12, 23) to LocalTime.of(18, 0), once.date to once.startTime)
        assertEquals(EventCategory.WORKOUT, once.category)

        val weekly = viewModel(EventFormRoute(title = "her salı 9'da rapor", isSpoken = true)).uiState.value.form!!
        assertEquals(Repeat.WEEKLY to setOf(DayOfWeek.TUESDAY), weekly.repeat to weekly.weekDays)

        // A title from elsewhere is not a sentence.
        assertEquals("Yarın spor", viewModel(EventFormRoute(title = "yarın spor")).uiState.value.form?.title)
    }

    @Test
    fun `a time is suggested unless one was named or it takes all day`() {
        fun state(title: String) = viewModel(EventFormRoute(title = title, isSpoken = true)).uiState.value

        val today = state("spor")
        assertEquals(LocalTime.of(18, 0) to true, today.form?.startTime to today.isTimeSuggested)
        assertFalse(today.hasChanges)
        assertEquals(LocalTime.of(9, 0), state("yarın spor").form?.startTime)
        assertEquals(LocalTime.of(20, 0) to false, state("20:00'de spor").run { form?.startTime to isTimeSuggested })
        assertEquals(null to false, state("tüm gün izin").run { form?.startTime to isTimeSuggested })
    }

    @Test
    fun `a suggested time is after work, one that was named stays`() = runTest {
        suggestions.setRhythm(
            DayRhythm(
                workDays = setOf(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY),
                workStart = LocalTime.of(9, 0),
                workEnd = LocalTime.of(18, 30),
            ),
        )
        fun state(title: String) = viewModel(EventFormRoute(title = title, isSpoken = true)).uiState.value

        // It is Tuesday, a little after five.
        assertEquals(LocalTime.of(18, 30), state("spor").form?.startTime)
        assertFalse(state("spor").hasChanges)
        assertEquals(LocalTime.of(18, 30), state("yarın spor").form?.startTime)
        assertEquals(LocalTime.of(9, 0), state("cuma spor").form?.startTime)
        assertEquals(LocalTime.of(10, 0), state("yarın 10:00'da toplantı").form?.startTime)
    }

    @Test
    fun `just before midnight the suggestion stays on the same day`() {
        val late = Clock.fixed(Instant.parse("2026-12-22T20:10:00Z"), ZoneOffset.UTC)
        val form = EventFormViewModel(EventFormRoute(title = "a"), repository, settings, suggestions, late).uiState.value.form!!

        assertEquals(LocalDate.of(2026, 12, 22) to LocalTime.of(23, 59), form.date to form.startTime)
    }

    @Test
    fun `all-day can be turned on and off`() {
        val viewModel = viewModel(EventFormRoute(title = "a"))

        viewModel.setAllDay(true)
        assertNull(viewModel.uiState.value.form?.startTime)

        viewModel.setAllDay(false)
        assertEquals(LocalTime.of(18, 0), viewModel.uiState.value.form?.startTime)
    }

    @Test
    fun `default reminder is suggested once there is a start time`() {
        settings.reminders.value = ReminderSettings(defaultMinutesBefore = 30)
        val viewModel = viewModel(EventFormRoute(title = "tüm gün a", isSpoken = true))
        assertNull(viewModel.uiState.value.form?.reminder)

        viewModel.setAllDay(false)
        viewModel.save()

        assertEquals(30, repository.events.value.single().reminderMinutesBefore)
    }

    @Test
    fun `save, edit and delete`() {
        viewModel(EventFormRoute(title = "İlk")).run {
            save()
            save()
            assertNotNull(uiState.value.outcome)
        }
        val id = repository.events.value.single().id

        viewModel(EventFormRoute(eventId = id)).run {
            setForm(uiState.value.form!!.copy(title = "İkinci"))
            save()
        }
        assertEquals(listOf(id to "İkinci"), repository.events.value.map { it.id to it.title })

        viewModel(EventFormRoute(eventId = id)).run {
            delete()
            assertNotNull(uiState.value.outcome)
        }
        assertTrue(repository.events.value.isEmpty())
    }

    @Test
    fun `shopping is recognised by the title and reported when created`() {
        val viewModel = viewModel(EventFormRoute(title = "marketten süt al"))
        assertEquals(EventCategory.SHOPPING, viewModel.uiState.value.form?.category)

        viewModel.save()

        val outcome = viewModel.uiState.value.outcome
        assertEquals(EventFormOutcome.Saved(repository.events.value.single(), isNew = true, isElsewhere = false), outcome)
        assertEquals(EventCategory.SHOPPING, repository.events.value.single().category)
        listOf("Marketing toplantısı", "Manavgat gezisi", "Dişçi", "Koşulları oku").forEach {
            assertEquals(it, EventCategory.GENERAL, suggestCategory(it))
        }
        listOf("Spor", "Akşam koşusu", "SPORA GİT").forEach {
            assertEquals(it, EventCategory.WORKOUT, suggestCategory(it))
        }
    }

    @Test
    fun `only changes of the user are worth asking about`() {
        val viewModel = viewModel(EventFormRoute(title = "yarın 18:00'de spor", isSpoken = true))
        val original = viewModel.uiState.value.form!!
        // Arrives after the form is shown.
        assertEquals(15, original.reminder)
        assertFalse(viewModel.uiState.value.hasChanges)

        viewModel.setForm(original.copy(title = "Yüzme"))
        assertTrue(viewModel.uiState.value.hasChanges)

        viewModel.setForm(original)
        assertFalse(viewModel.uiState.value.hasChanges)

        viewModel.setForm(original.copy(reminderChoice = ReminderChoice(5)))
        viewModel.save()
        assertFalse(viewModel.uiState.value.hasChanges)
    }

    @Test
    fun `tells when the event ends up on another day`() {
        fun EventFormViewModel.isElsewhere() = (uiState.value.outcome as EventFormOutcome.Saved).isElsewhere

        assertTrue(viewModel(EventFormRoute(title = "yarın spor", isSpoken = true)).apply { save() }.isElsewhere())
        val id = repository.events.value.single().id
        assertFalse(viewModel(EventFormRoute(eventId = id)).apply { save() }.isElsewhere())

        val moved = viewModel(EventFormRoute(eventId = id))
        moved.setForm(moved.uiState.value.form!!.withDate(LocalDate.of(2026, 12, 30)))
        moved.save()
        assertTrue(moved.isElsewhere())
    }

    @Test
    fun `a deleted event can be put back`() {
        viewModel(EventFormRoute(title = "Dişçi")).save()
        val event = repository.events.value.single()
        val viewModel = viewModel(EventFormRoute(eventId = event.id)).apply { delete() }
        assertTrue(repository.events.value.isEmpty())

        val notices = NoticeViewModel(repository, clock)
        val notice = Notice.Deleted((viewModel.uiState.value.outcome as EventFormOutcome.Deleted).undo)
        notices.show(notice)
        notices.undo(notice)

        assertEquals(listOf(event), repository.events.value)
        assertNull(notices.notice.value)
    }

    @Test
    fun `blank title is not saved`() {
        viewModel(EventFormRoute(title = "  ")).save()

        assertTrue(repository.events.value.isEmpty())
    }

    @Test
    fun `closes when the event no longer exists`() {
        assertEquals(EventFormOutcome.Gone, viewModel(EventFormRoute(eventId = "gone")).uiState.value.outcome)
    }

    private fun viewModel(route: EventFormRoute) = EventFormViewModel(route, repository, settings, suggestions, clock)
}
