package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.GoogleAccount
import com.m2redx.whtandroid.domain.model.Profile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {

    /** Null while no account is connected. */
    val profile: Flow<Profile?>

    /**
     * Remembers the account, then fetches its photo. Without a connection the profile stays without one.
     *
     * @throws java.io.IOException if the profile could not be saved.
     */
    suspend fun connect(account: GoogleAccount)

    /**
     * Removes the profile and its photo from this device.
     *
     * @throws java.io.IOException if they could not be removed.
     */
    suspend fun disconnect()
}
