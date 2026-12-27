package com.m2redx.whtandroid.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.m2redx.whtandroid.data.local.ShoppingItemEntity
import com.m2redx.whtandroid.data.local.WhtDatabase
import com.m2redx.whtandroid.data.local.WorkoutExerciseEntity
import com.m2redx.whtandroid.data.local.toEntity
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.ExerciseKind
import com.m2redx.whtandroid.domain.model.SetValues
import com.m2redx.whtandroid.domain.recurrence.OccurrenceCalculator
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineEventRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, WhtDatabase::class.java).build()
    private val repository = repositoryFor(database)
    private val monday = LocalDate.of(2026, 12, 21)

    @After
    fun closeDatabase() = database.close()

    @Test
    fun savedEventIsReadBackUnchanged() = runTest {
        val event = event("a", monday.atTime(10, 0)).copy(
            description = "Açıklama",
            endAt = millis(monday.atTime(11, 0)),
            recurrenceRule = "FREQ=DAILY",
            reminderMinutesBefore = 15,
        )

        repository.saveEvent(event)

        assertEquals(event, repository.getEvent("a"))
        assertNull(repository.getEvent("missing"))
    }

    @Test
    fun eventsSurviveReopeningTheDatabase() = runTest {
        val name = "reopen-test.db"
        context.deleteDatabase(name)
        val event = event("a", monday.atTime(8, 0)).copy(recurrenceRule = "FREQ=DAILY")
        fun open() = Room.databaseBuilder(context, WhtDatabase::class.java, name).build()

        try {
            open().let { db ->
                repositoryFor(db).saveEvent(event)
                repositoryFor(db).setCompleted(event, monday, isCompleted = true)
                db.close()
            }
            val reopened = open()
            val occurrence = repositoryFor(reopened).observeOccurrences(monday, monday, ISTANBUL).first().single()
            reopened.close()

            assertEquals(event, occurrence.event)
            assertTrue(occurrence.isCompleted)
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun dayIsOrderedWithAllDayFirstThenByTime() = runTest {
        repository.saveEvent(event("evening", monday.atTime(18, 0)))
        repository.saveEvent(event("routine", monday.minusDays(30).atTime(8, 0)).copy(recurrenceRule = "FREQ=DAILY"))
        repository.saveEvent(event("all-day", monday.atStartOfDay()).copy(isAllDay = true))
        repository.saveEvent(event("late", monday.atTime(23, 59)))
        repository.saveEvent(event("yesterday", monday.minusDays(1).atTime(23, 59)))
        repository.saveEvent(event("tomorrow", monday.plusDays(1).atStartOfDay()))
        repository.saveEvent(event("undated", null))

        assertEquals(listOf("all-day", "routine", "evening", "late"), idsOn(monday))
    }

    @Test
    fun eventFromFarAwayZoneIsFoundOnTheViewersDay() = runTest {
        val kiritimati = ZoneId.of("Pacific/Kiritimati") // UTC+14
        val start = monday.plusDays(1).atTime(0, 30).atZone(kiritimati).toInstant()
        repository.saveEvent(event("a", null).copy(startAt = start.toEpochMilli(), timezone = kiritimati.id))

        val occurrence = repository.observeOccurrences(monday, monday, ISTANBUL).first().single()

        assertEquals(monday, occurrence.date)
    }

    @Test
    fun completingRecurringEventChangesOnlyThatDay() = runTest {
        val event = event("a", monday.atTime(8, 0)).copy(recurrenceRule = "FREQ=DAILY")
        repository.saveEvent(event)
        suspend fun states() = repository.observeOccurrences(monday, monday.plusDays(2), ISTANBUL)
            .first().map { it.isCompleted }

        repository.setCompleted(event, monday.plusDays(1), isCompleted = true)
        repository.setCompleted(event, monday.plusDays(1), isCompleted = true)
        assertEquals(listOf(false, true, false), states())

        repository.setCompleted(event, monday.plusDays(1), isCompleted = false)
        assertEquals(listOf(false, false, false), states())
    }

    @Test
    fun completingOneOffEventUpdatesItAndItsTimestamp() = runTest {
        val event = event("a", monday.atTime(8, 0))
        repository.saveEvent(event)

        repository.setCompleted(event, monday, isCompleted = true)

        assertEquals(event.copy(isCompleted = true, updatedAt = NOW.toEpochMilli()), repository.getEvent("a"))
    }

    @Test
    fun editingRecurringEventKeepsItsCompletions() = runTest {
        val event = event("a", monday.atTime(8, 0)).copy(recurrenceRule = "FREQ=DAILY")
        repository.saveEvent(event)
        repository.setCompleted(event, monday, isCompleted = true)

        repository.saveEvent(event.copy(title = "Yeni ad"))

        val occurrence = repository.observeOccurrences(monday, monday, ISTANBUL).first().single()
        assertEquals("Yeni ad", occurrence.event.title)
        assertTrue(occurrence.isCompleted)
    }

    @Test
    fun deletingEventAlsoRemovesItsCompletions() = runTest {
        val event = event("a", monday.atTime(8, 0)).copy(recurrenceRule = "FREQ=DAILY")
        repository.saveEvent(event)
        repository.setCompleted(event, monday, isCompleted = true)

        repository.deleteEvent("a")

        assertTrue(idsOn(monday).isEmpty())
        val day = monday.toEpochDay()
        assertTrue(database.eventDao().observeCompletions(day, day).first().isEmpty())
    }

    @Test
    fun undoingADeletionBringsEverythingBack() = runTest {
        val event = event("a", monday.atTime(8, 0)).copy(recurrenceRule = "FREQ=DAILY")
        val day = monday.toEpochDay()
        repository.saveEvent(event)
        repository.setCompleted(event, monday, isCompleted = true)
        val milk = ShoppingItemEntity("milk", "a", day, "Süt", "2 litre", isChecked = true, createdAt = 1)
        database.eventDao().insertContent(emptyList(), listOf(milk), emptyList(), emptyList())
        database.workoutDao().insertExercise(WorkoutExerciseEntity(7, "a", day, "Squat", "squat", ExerciseKind.STRENGTH))
        database.workoutDao().insertSet(SetValues.Strength(10, 60_000).toEntity(exerciseId = 7))
        suspend fun content() = with(database.eventDao()) {
            listOf(findById("a"), findCompletions("a"), findShoppingItems("a"), findExercises("a"))
        }
        val before = content()

        val undo = repository.deleteEvent("a")
        assertEquals(listOf(null, emptyList<Any>(), emptyList<Any>(), emptyList<Any>()), content())

        undo()
        undo()
        assertEquals(before, content())
    }

    @Test
    fun undatedEventsListOpenOnesFirst() = runTest {
        repository.saveEvent(event("done", null).copy(isCompleted = true, createdAt = 3))
        repository.saveEvent(event("older", null).copy(createdAt = 1))
        repository.saveEvent(event("newer", null).copy(createdAt = 2))
        repository.saveEvent(event("dated", monday.atTime(8, 0)))

        assertEquals(listOf("newer", "older", "done"), repository.observeUndatedEvents().first().map { it.id })
    }

    private suspend fun idsOn(date: LocalDate) =
        repository.observeOccurrences(date, date, ISTANBUL).first().map { it.event.id }

    @Test
    fun completingAPlanToDrinkCountsItsGlassesOnce() = runTest {
        val water = OfflineWaterRepository(database.waterDao())
        suspend fun glasses() = water.observeGlasses(monday, monday.plusDays(1)).first()
        val daily = event("Su iç (2 bardak)", monday.atTime(8, 0)).copy(recurrenceRule = "FREQ=DAILY")
        val once = event("Su iç", monday.atTime(9, 0)).copy(type = EventType.TASK)
        listOf(daily, once).forEach { repository.saveEvent(it) }

        // The second time, as when a reminder and the list are both used.
        repeat(2) { repository.setCompleted(daily, monday.plusDays(1), isCompleted = true) }
        repeat(2) { repository.setCompleted(once, monday, isCompleted = true) }
        assertEquals(mapOf(monday to 1, monday.plusDays(1) to 2), glasses())

        repeat(2) { repository.setCompleted(daily, monday.plusDays(1), isCompleted = false) }
        water.addGlasses(monday, -1)
        repository.setCompleted(once, monday, isCompleted = false)
        assertEquals(mapOf(monday to 0, monday.plusDays(1) to 0), glasses())
    }

    private fun repositoryFor(database: WhtDatabase) =
        OfflineEventRepository(database.eventDao(), OccurrenceCalculator(), Clock.fixed(NOW, ZoneOffset.UTC))

    private fun millis(time: LocalDateTime) = time.atZone(ISTANBUL).toInstant().toEpochMilli()

    private fun event(id: String, start: LocalDateTime?) = Event(
        id = id,
        title = id,
        description = null,
        type = EventType.TASK,
        startAt = start?.let(::millis),
        endAt = null,
        isAllDay = false,
        timezone = ISTANBUL.id,
        recurrenceRule = null,
        reminderMinutesBefore = null,
        isCompleted = false,
        createdAt = 0,
        updatedAt = 0,
    )

    private companion object {
        val ISTANBUL: ZoneId = ZoneId.of("Europe/Istanbul")
        val NOW: Instant = Instant.parse("2026-12-21T09:00:00Z")
    }
}
