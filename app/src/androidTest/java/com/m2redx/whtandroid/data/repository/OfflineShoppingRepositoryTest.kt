package com.m2redx.whtandroid.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.m2redx.whtandroid.data.local.WhtDatabase
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.ListProgress
import com.m2redx.whtandroid.domain.recurrence.OccurrenceCalculator
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OfflineShoppingRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, WhtDatabase::class.java).build()
    private var now = Instant.parse("2026-12-21T09:00:00Z")
    private val clock = object : Clock() {
        override fun getZone() = ZoneOffset.UTC
        override fun withZone(zone: ZoneId) = this
        override fun instant(): Instant = now.also { now = now.plusSeconds(1) }
    }
    private val events = OfflineEventRepository(database.eventDao(), OccurrenceCalculator(), clock)
    private val repository = OfflineShoppingRepository(database.shoppingDao(), clock)
    private val monday = LocalDate.of(2026, 12, 21)
    private val oneOff = EventDay("a", date = null)

    @Before
    fun saveEvent() = runBlocking { events.saveEvent(event()) }

    @After
    fun closeDatabase() = database.close()

    @Test
    fun openItemsComeFirstAndProgressIsCounted() = runTest {
        listOf("Süt", "Ekmek", "Çay").forEach { repository.addItem(oneOff, it, null) }
        repository.updateItem(items(oneOff).first().copy(isChecked = true))

        assertEquals(listOf("Ekmek", "Çay", "Süt"), names(oneOff))
        assertEquals(mapOf(oneOff to ListProgress(1, 3)), repository.observeProgress().first())
    }

    @Test
    fun addingAProductAgainReopensIt() = runTest {
        repository.addItem(oneOff, "Süt", "1 litre")
        repository.updateItem(items(oneOff).single().copy(isChecked = true))

        repository.addItem(oneOff, "SÜT", null)
        assertEquals("1 litre" to false, items(oneOff).single().run { quantity to isChecked })
        repository.addItem(oneOff, "süt", "2 litre")
        assertEquals("2 litre", items(oneOff).single().quantity)
    }

    @Test
    fun productsAreRankedByUseAndOutliveTheList() = runTest {
        listOf("Süt", "Ekmek", "Ekmek", "Çay").forEach { repository.addItem(oneOff, it, null) }

        events.deleteEvent("a")

        assertTrue(items(oneOff).isEmpty())
        assertEquals(listOf("Ekmek", "Çay", "Süt"), repository.observeFrequentProducts().first())
    }

    @Test
    fun recurringEventHasAListPerDayAndLeftoversCanBeMoved() = runTest {
        val (first, second, third) = listOf(0L, 7L, 14L).map { EventDay("a", monday.plusDays(it)) }
        repository.addItem(first, "Süt", null)
        repository.addItem(second, "Ekmek", null)
        repository.addItem(second, "Çay", null)
        repository.updateItem(items(second).first().copy(isChecked = true))
        assertTrue(repository.observeLeftovers(first).first().isEmpty())

        val leftovers = repository.observeLeftovers(third).first()
        assertEquals(listOf("Çay"), leftovers.map { it.name })
        repository.moveItems(leftovers.map { it.id }, third)

        assertEquals(listOf(listOf("Süt"), listOf("Ekmek"), listOf("Çay")), listOf(first, second, third).map { names(it) })
        assertTrue(repository.observeLeftovers(third).first().isEmpty())
    }

    @Test
    fun listFollowsWhenTheEventStartsOrStopsRepeating() = runTest {
        repository.addItem(oneOff, "Süt", null)

        // Starts on a Monday but repeats on Wednesdays, so the first list is Wednesday's.
        events.saveEvent(event().copy(recurrenceRule = "FREQ=WEEKLY;BYDAY=WE"))
        assertEquals(listOf("Süt"), names(EventDay("a", monday.plusDays(2))))

        events.saveEvent(event().copy(title = "Yeni ad", recurrenceRule = "FREQ=WEEKLY;BYDAY=WE"))
        assertEquals(listOf("Süt"), names(EventDay("a", monday.plusDays(2))))
    }

    @Test
    fun listOfTheFirstDayIsKeptWhenTheEventStopsRepeatingAndLosesItsDate() = runTest {
        events.saveEvent(event().copy(recurrenceRule = "FREQ=DAILY"))
        repository.addItem(EventDay("a", monday), "Süt", null)

        events.saveEvent(event().copy(startAt = null))

        assertEquals(listOf("Süt"), names(oneOff))
    }

    private suspend fun items(day: EventDay) = repository.observeItems(day).first()

    private suspend fun names(day: EventDay) = items(day).map { it.name }

    private fun event() = Event(
        id = "a",
        title = "Market",
        description = null,
        type = EventType.TASK,
        startAt = monday.atTime(10, 0).atZone(ZoneId.of("Europe/Istanbul")).toInstant().toEpochMilli(),
        endAt = null,
        isAllDay = false,
        timezone = "Europe/Istanbul",
        recurrenceRule = null,
        reminderMinutesBefore = null,
        isCompleted = false,
        createdAt = 0,
        updatedAt = 0,
        category = EventCategory.SHOPPING,
    )
}
