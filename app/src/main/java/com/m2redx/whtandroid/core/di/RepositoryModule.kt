package com.m2redx.whtandroid.core.di

import com.m2redx.whtandroid.data.repository.OfflineEventRepository
import com.m2redx.whtandroid.domain.repository.EventRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface RepositoryModule {

    @Binds
    fun bindEventRepository(repository: OfflineEventRepository): EventRepository
}
