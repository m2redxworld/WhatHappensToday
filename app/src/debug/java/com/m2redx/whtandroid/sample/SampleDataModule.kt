package com.m2redx.whtandroid.sample

import android.content.Context
import androidx.core.content.edit
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.m2redx.whtandroid.data.local.EventDao
import com.m2redx.whtandroid.data.local.toEntity
import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.WorkoutRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Provider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Module
@InstallIn(SingletonComponent::class)
object SampleDataModule {

    @Provides
    @IntoSet
    fun provideSampleDataCallback(eventDao: Provider<EventDao>, clock: Clock): RoomDatabase.Callback =
        SampleDataCallback(eventDao, clock)

    @Provides
    @IntoSet
    fun provideSampleWorkoutsCallback(
        @ApplicationContext context: Context,
        eventRepository: Provider<EventRepository>,
        workoutRepository: Provider<WorkoutRepository>,
        clock: Clock,
    ): RoomDatabase.Callback = SampleWorkoutsCallback(context, eventRepository, workoutRepository, clock)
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

/** Runs once for each installation, also when there is data already. Samples that were deleted do not come back. */
internal class SampleWorkoutsCallback(
    private val context: Context,
    private val eventRepository: Provider<EventRepository>,
    private val workoutRepository: Provider<WorkoutRepository>,
    private val clock: Clock,
) : RoomDatabase.Callback() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onOpen(db: SupportSQLiteDatabase) {
        val preferences = context.getSharedPreferences("sample-data", Context.MODE_PRIVATE)
        if (preferences.getBoolean(WORKOUTS_ADDED, false)) return
        preferences.edit { putBoolean(WORKOUTS_ADDED, true) }
        scope.launch {
            val zone = ZoneId.systemDefault()
            sampleWorkouts(LocalDate.now(clock.withZone(zone)), zone, clock.millis()).forEach { add(it) }
        }
    }

    private suspend fun add(workout: SampleWorkout) {
        val workouts = workoutRepository.get()
        val day = EventDay(workout.event.id, date = null)
        eventRepository.get().saveEvent(workout.event)
        workout.exercises.forEach { exercise ->
            workouts.addExercise(day, exercise.name, exercise.kind)
            val id = workouts.observeExercises(day).first().last().id
            exercise.sets.forEach { workouts.addSet(id, it) }
        }
    }

    private companion object {
        const val WORKOUTS_ADDED = "workouts-added"
    }
}
