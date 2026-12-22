package com.m2redx.whtandroid.sample

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.m2redx.whtandroid.data.local.EventDao
import com.m2redx.whtandroid.data.local.toEntity
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Provider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Module
@InstallIn(SingletonComponent::class)
object SampleDataModule {

    @Provides
    @IntoSet
    fun provideSampleDataCallback(eventDao: Provider<EventDao>, clock: Clock): RoomDatabase.Callback =
        SampleDataCallback(eventDao, clock)
}

/** Runs once, when the database file is created. Clear the app's data to get fresh samples. */
internal class SampleDataCallback(
    // A provider, because the DAO comes from the database this callback is attached to.
    private val eventDao: Provider<EventDao>,
    private val clock: Clock,
) : RoomDatabase.Callback() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate(db: SupportSQLiteDatabase) {
        scope.launch {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(clock.withZone(zone))
            eventDao.get().upsertAll(sampleEvents(today, zone, clock.millis()).map { it.toEntity() })
        }
    }
}
