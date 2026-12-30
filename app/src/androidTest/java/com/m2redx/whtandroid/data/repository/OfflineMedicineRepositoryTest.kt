package com.m2redx.whtandroid.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.m2redx.whtandroid.data.local.WhtDatabase
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.recurrence.OccurrenceCalculator
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineMedicineRepositoryTest {

    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.of(2026, 12, 24)
    private val clock = Clock.fixed(today.atTime(12, 0).atZone(zone).toInstant(), zone)
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(),
        WhtDatabase::class.java,
    ).build()
    private val events = OfflineEventRepository(database.eventDao(), OccurrenceCalculator(), clock)
    private val repository = OfflineMedicineRepository(database.medicineDao(), clock)
    private val morning = LocalTime.of(8, 0)
    private val evening = LocalTime.of(20, 0)

    @After
    fun tearDown() = database.close()

    @Test
    fun everyTimeGetsADailyEventFromItsNextTurnOn() = runTest {
        repository.saveMedicine("m", "Magnezyum", halvesPerDose = 2, remainingHalves = 20, times = setOf(evening, morning))

        val doses = doses()
        assertEquals(listOf(today.plusDays(1), today), doses.map { it.firstDate })
        assertTrue(doses.all { it.title == "Magnezyum" && it.recurrence != null && it.reminderMinutesBefore == 0 })
        val medicine = repository.observeMedicines().first().single()
        assertEquals(listOf(morning, evening), medicine.times)
        assertEquals(5, medicine.daysLeft)
    }

    @Test
    fun takingADoseUsesItUpAndUndoingGivesItBack() = runTest {
        repository.saveMedicine("m", "Magnezyum", halvesPerDose = 3, remainingHalves = 10, times = setOf(evening))
        val dose = doses().single()

        // Twice the same is still one dose.
        repeat(2) { events.setCompleted(dose, today, isCompleted = true) }
        assertEquals(7, remaining())
        events.setCompleted(dose, today, isCompleted = false)
        assertEquals(10, remaining())

        repository.addStock("m", 60)
        assertEquals(70, remaining())
    }

    @Test
    fun itNeverHasLessThanNothingAndWithoutACountThereIsNone() = runTest {
        repository.saveMedicine("m", "Magnezyum", halvesPerDose = 2, remainingHalves = 1, times = setOf(evening))
        events.setCompleted(doses().single(), today, isCompleted = true)
        assertEquals(0, remaining())

        repository.saveMedicine("m", "Magnezyum", halvesPerDose = 2, remainingHalves = null, times = setOf(evening))
        repository.addStock("m", 10)
        assertNull(remaining())
    }

    @Test
    fun changesKeepWhatWasDoneAtTheOtherTimes() = runTest {
        repository.saveMedicine("m", "Magnezyum", 2, null, setOf(morning, evening))
        val (first, second) = doses()
        events.saveEvent(second.copy(title = "Yemekten sonra"))
        events.setCompleted(second, today, isCompleted = true)

        repository.saveMedicine("m", "Çinko", 2, null, setOf(LocalTime.of(14, 0), evening))

        val doses = doses()
        assertEquals(listOf("Çinko", "Yemekten sonra"), doses.map { it.title })
        assertEquals(second.id, doses.last().id)
        assertTrue(doses.none { it.id == first.id })
        assertEquals(setOf(today), events.observeCompletedDays().first()[second.id])
    }

    @Test
    fun itsEventsGoWithIt() = runTest {
        repository.saveMedicine("m", "Magnezyum", 2, null, setOf(morning, evening))
        repository.saveMedicine("n", "Çinko", 2, null, setOf(morning))

        repository.removeMedicine("m")

        assertEquals(listOf("Çinko"), repository.observeMedicines().first().map { it.name })
        assertEquals(listOf("Çinko"), doses().map { it.title })
    }

    private suspend fun remaining() = repository.observeMedicines().first().single().remainingHalves

    /** In the order of the day. */
    private suspend fun doses(): List<Event> = events.observeOccurrences(today, today.plusDays(1), zone).first()
        .distinctBy { it.event.id }
        .sortedBy { it.startAt!!.atZone(zone).toLocalTime() }
        .map { it.event }
}
