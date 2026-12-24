package com.m2redx.whtandroid.data.repository

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.m2redx.whtandroid.data.local.WhtDatabase
import com.m2redx.whtandroid.domain.model.Period
import com.m2redx.whtandroid.domain.repository.CycleSettings
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class OfflineCycleRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, WhtDatabase::class.java).build()
    private val file = File(context.cacheDir, "cycle-${UUID.randomUUID()}.preferences_pb")
    private val scope = CoroutineScope(Dispatchers.IO)
    private val repository =
        OfflineCycleRepository(database.periodDao(), PreferenceDataStoreFactory.create(scope = scope) { file })

    @After
    fun tearDown() {
        database.close()
        scope.cancel()
        file.delete()
    }

    @Test
    fun periodsAreKeptNewestFirstAndCanBeMoved() = runBlocking {
        val day = LocalDate.of(2026, 12, 1)
        val old = Period(day.minusDays(28), day.minusDays(24))
        val new = Period(day)
        repository.savePeriod(old)
        repository.savePeriod(new)
        assertEquals(listOf(new, old), repository.observePeriods().first())

        val moved = Period(day.plusDays(1), day.plusDays(5))
        repository.savePeriod(moved, replaced = new)
        assertEquals(listOf(moved, old), repository.observePeriods().first())

        repository.removePeriod(old)
        assertEquals(listOf(moved), repository.observePeriods().first())
        repository.removeAll()
        assertEquals(emptyList<Period>(), repository.observePeriods().first())
    }

    @Test
    fun trackingIsOffUntilItIsTurnedOn() = runBlocking {
        assertEquals(CycleSettings(isOn = false, reminds = true), repository.settings.first())
        repository.setSettings(CycleSettings(isOn = true, reminds = false))
        assertEquals(CycleSettings(isOn = true, reminds = false), repository.settings.first())
    }
}
