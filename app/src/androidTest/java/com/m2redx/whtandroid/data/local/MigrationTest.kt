package com.m2redx.whtandroid.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.m2redx.whtandroid.domain.model.EventCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), WhtDatabase::class.java)

    @Test
    fun eventsAndCompletionsFromVersion1AreKept() = runTest {
        helper.createDatabase(NAME, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO events (id, title, type, startAt, isAllDay, timezone, recurrenceRule, isCompleted,
                    createdAt, updatedAt)
                VALUES ('a', 'Vitamin al', 'ROUTINE', 5, 0, 'Europe/Istanbul', 'FREQ=DAILY', 0, 1, 2)
                """,
            )
            db.execSQL("INSERT INTO event_completions (eventId, scheduledEpochDay) VALUES ('a', 20000)")
        }
        helper.runMigrationsAndValidate(NAME, 10, true).close()

        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.databaseBuilder(context, WhtDatabase::class.java, NAME).build()
        try {
            val event = database.eventDao().findById("a")!!
            assertEquals("Vitamin al", event.title)
            assertEquals("FREQ=DAILY", event.recurrenceRule)
            assertEquals(EventCategory.GENERAL, event.category)
            assertEquals(1, database.eventDao().observeCompletions(20000, 20000).first().size)
        } finally {
            database.close()
            context.deleteDatabase(NAME)
        }
    }

    @Test
    fun shoppingListsFromVersion2AreKept() {
        helper.createDatabase(NAME, 2).use { db ->
            db.execSQL(
                """
                INSERT INTO events (id, title, type, isAllDay, timezone, isCompleted, createdAt, updatedAt, category)
                VALUES ('a', 'Market', 'TASK', 0, 'Europe/Istanbul', 0, 1, 2, 'SHOPPING')
                """,
            )
            db.execSQL("INSERT INTO shopping_items VALUES ('i', 'a', 0, 'Süt', '2 litre', 0, 1)")
        }

        helper.runMigrationsAndValidate(NAME, 10, true).use { db ->
            db.query("SELECT name FROM shopping_items").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Süt", cursor.getString(0))
            }
        }
        ApplicationProvider.getApplicationContext<Context>().deleteDatabase(NAME)
    }

    @Test
    fun workoutsFromVersion3AreKept() {
        helper.createDatabase(NAME, 3).use { db ->
            db.execSQL(
                """
                INSERT INTO events (id, title, type, isAllDay, timezone, isCompleted, createdAt, updatedAt, category)
                VALUES ('a', 'Spor', 'TASK', 0, 'Europe/Istanbul', 0, 1, 2, 'WORKOUT')
                """,
            )
            db.execSQL("INSERT INTO workout_exercises VALUES (1, 'a', 0, 'Squat', 'squat', 'STRENGTH')")
            db.execSQL("INSERT INTO workout_sets VALUES (1, 1, 10, 100000, NULL, NULL)")
        }

        helper.runMigrationsAndValidate(NAME, 10, true).use { db ->
            db.query("SELECT weightGrams FROM workout_sets").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(100_000, cursor.getInt(0))
            }
        }
        ApplicationProvider.getApplicationContext<Context>().deleteDatabase(NAME)
    }

    @Test
    fun foodFromVersion4IsKept() {
        helper.createDatabase(NAME, 4).use { db ->
            db.execSQL("INSERT INTO food_entries VALUES (1, 20000, 'LUNCH', 'Ayran', 'ayran', NULL, 75, 2)")
        }

        helper.runMigrationsAndValidate(NAME, 10, true).use { db ->
            db.query("SELECT calories, carbs FROM food_entries").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(75, cursor.getInt(0))
                assertTrue(cursor.isNull(1))
            }
        }
        ApplicationProvider.getApplicationContext<Context>().deleteDatabase(NAME)
    }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
