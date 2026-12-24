package com.m2redx.whtandroid.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.m2redx.whtandroid.data.local.WhtDatabase
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.Pet
import com.m2redx.whtandroid.domain.model.PetKind
import com.m2redx.whtandroid.domain.recurrence.OccurrenceCalculator
import java.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class OfflinePetRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, WhtDatabase::class.java).build()
    private val repository = OfflinePetRepository(database.petDao(), Clock.systemUTC())
    private val events = OfflineEventRepository(database.eventDao(), OccurrenceCalculator(), Clock.systemUTC())
    private val pamuk = Pet("p", "Pamuk", PetKind.CAT)

    @After
    fun closeDatabase() = database.close()

    private fun event(id: String, title: String, petId: String?) = Event(
        id, title, null, EventType.ROUTINE, 5, null, false, "UTC", "FREQ=DAILY", 15, false, 1, 2, petId = petId,
    )

    @Test
    fun renamingAndRemovingAPetReachesItsOwnEventsOnly() = runTest {
        repository.savePet(pamuk)
        events.saveEvent(event("a", "Besleme · Pamuk", "p"))
        events.saveEvent(event("b", "Pamuk al", null))

        repository.savePet(pamuk.copy(name = "Boncuk"))
        assertEquals(listOf(pamuk.copy(name = "Boncuk")), repository.observePets().first())
        assertEquals(listOf("Besleme · Boncuk"), repository.observeCares("p").first().map { it.title })
        assertEquals("Pamuk al", events.getEvent("b")?.title)

        repository.removePet("p")
        assertEquals(emptyList<Pet>(), repository.observePets().first())
        assertNull(events.getEvent("a"))
        assertNotNull(events.getEvent("b"))
    }
}
