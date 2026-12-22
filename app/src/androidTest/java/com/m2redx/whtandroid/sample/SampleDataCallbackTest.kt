package com.m2redx.whtandroid.sample

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.m2redx.whtandroid.data.local.WhtDatabase
import java.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SampleDataCallbackTest {

    @Test
    fun newDatabaseIsFilledWithSampleEvents() = runTest {
        lateinit var database: WhtDatabase
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            WhtDatabase::class.java,
        ).addCallback(SampleDataCallback({ database.eventDao() }, Clock.systemUTC())).build()

        val undated = database.eventDao().observeUndated().first { it.isNotEmpty() }
        val dated = database.eventDao().observeCandidates(0, Long.MAX_VALUE).first { it.isNotEmpty() }
        database.close()

        assertEquals(1, undated.size)
        assertEquals(7, dated.size)
    }
}
