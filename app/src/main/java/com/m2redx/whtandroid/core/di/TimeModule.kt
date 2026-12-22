package com.m2redx.whtandroid.core.di

import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.core.time.SystemCurrentTime
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
object TimeModule {

    /** For the current instant only. Read the zone when needed, because the user can change it at any time. */
    @Provides
    fun provideClock(): Clock = Clock.systemUTC()

    @Provides
    fun provideCurrentTime(currentTime: SystemCurrentTime): CurrentTime = currentTime
}
