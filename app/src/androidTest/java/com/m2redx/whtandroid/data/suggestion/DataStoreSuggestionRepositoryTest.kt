package com.m2redx.whtandroid.data.suggestion

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.m2redx.whtandroid.domain.model.DayRhythm
import java.io.File
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class DataStoreSuggestionRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val file = File(context.cacheDir, "suggestions-${UUID.randomUUID()}.preferences_pb")
    private val scope = CoroutineScope(Dispatchers.IO)
    private val repository = DataStoreSuggestionRepository(PreferenceDataStoreFactory.create(scope = scope) { file })

    @After
    fun tearDown() {
        scope.cancel()
        file.delete()
    }

    @Test
    fun rhythmAndAnswersAreKept() = runBlocking {
        assertEquals(DayRhythm(), repository.rhythm.first())

        val rhythm = DayRhythm(
            LocalTime.of(7, 30), LocalTime.MIDNIGHT, LocalTime.of(8, 0), LocalTime.of(12, 30), LocalTime.of(19, 5), 8,
            listOf("D vitamini", "Demir"), setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY), LocalTime.of(22, 0), LocalTime.of(6, 0),
        )
        repository.setRhythm(rhythm)
        assertEquals(rhythm, repository.rhythm.first())
        repository.setRhythm(DayRhythm())
        assertEquals(DayRhythm(), repository.rhythm.first())

        repository.accept("a")
        repository.dismiss("b")
        repository.dismiss("c")
        assertEquals(setOf("a") to setOf("b", "c"), repository.accepted.first() to repository.dismissed.first())
        repository.restoreDismissed()
        assertEquals(setOf("a") to emptySet<String>(), repository.accepted.first() to repository.dismissed.first())
    }
}
