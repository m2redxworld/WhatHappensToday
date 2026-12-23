package com.m2redx.whtandroid

import android.app.Application
import com.m2redx.whtandroid.core.di.ApplicationScope
import com.m2redx.whtandroid.domain.reminder.ReminderCoordinator
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@HiltAndroidApp
class WhtApplication : Application() {

    @Inject lateinit var reminderCoordinator: ReminderCoordinator

    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        scope.launch { reminderCoordinator.followChanges() }
    }
}
