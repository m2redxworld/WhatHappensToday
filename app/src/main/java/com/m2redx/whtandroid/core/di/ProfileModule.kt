package com.m2redx.whtandroid.core.di

import com.m2redx.whtandroid.core.account.GoogleSignIn
import com.m2redx.whtandroid.data.profile.CredentialGoogleSignIn
import com.m2redx.whtandroid.data.profile.DataStoreProfileRepository
import com.m2redx.whtandroid.data.profile.HttpPhotoSource
import com.m2redx.whtandroid.data.profile.PhotoSource
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface ProfileModule {

    @Binds
    fun bindGoogleSignIn(signIn: CredentialGoogleSignIn): GoogleSignIn

    @Binds
    fun bindProfileRepository(repository: DataStoreProfileRepository): ProfileRepository

    @Binds
    fun bindPhotoSource(source: HttpPhotoSource): PhotoSource
}
