package com.m2redx.whtandroid.core.di

import android.util.Log
import com.m2redx.whtandroid.data.reminder.AlarmReminderScheduler
import com.m2redx.whtandroid.data.reminder.DataStoreReminderHistory
import com.m2redx.whtandroid.data.reminder.SystemReminderNotifier
import com.m2redx.whtandroid.data.workout.AndroidRestAlarm
import com.m2redx.whtandroid.domain.reminder.ReminderHistory
import com.m2redx.whtandroid.domain.reminder.ReminderNotifier
import com.m2redx.whtandroid.domain.reminder.ReminderScheduler
import com.m2redx.whtandroid.domain.workout.RestAlarm
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** For work that must go on when no screen is open. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
abstract class ReminderModule {

    @Binds
    abstract fun bindScheduler(scheduler: AlarmReminderScheduler): ReminderScheduler

    @Binds
    abstract fun bindNotifier(notifier: SystemReminderNotifier): ReminderNotifier

    @Binds
    abstract fun bindHistory(history: DataStoreReminderHistory): ReminderHistory

    @Binds
    abstract fun bindRestAlarm(alarm: AndroidRestAlarm): RestAlarm

    companion object {
        @Provides
        @Singleton
        @ApplicationScope
        fun provideApplicationScope(): CoroutineScope = CoroutineScope(
            SupervisorJob() + Dispatchers.Default +
                // A failure in the background must not close the app while the user is in it.
                CoroutineExceptionHandler { _, error -> Log.e("ApplicationScope", "Background work failed", error) },
        )
    }
}
