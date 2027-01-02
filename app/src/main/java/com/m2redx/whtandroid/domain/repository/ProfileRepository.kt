package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.GoogleAccount
import com.m2redx.whtandroid.domain.model.PersonalDetails
import com.m2redx.whtandroid.domain.model.Profile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {

    /** Null while there is no account, and the user has not entered anything either. */
    val profile: Flow<Profile?>

    /**
     * Remembers the account, then fetches its photo. Without a connection the profile stays without one.
     *
     * @throws java.io.IOException if the profile could not be saved.
     */
    suspend fun connect(account: GoogleAccount)

    /**
     * Removes what came from the account from this device. What the user entered stays.
     *
     * @throws java.io.IOException if they could not be removed.
     */
    suspend fun disconnect()

    /**
     * Takes the place of the account's name. Null goes back to that.
     *
     * @throws java.io.IOException if it could not be saved.
     */
    suspend fun setOwnName(name: String?)

    /**
     * Keeps a small copy of the picture at [uri], in place of the account's photo. Null goes back to that.
     *
     * @throws java.io.IOException if the picture could not be read or saved.
     */
    suspend fun setOwnPhoto(uri: String?)

    val body: Flow<BodyInfo>

    /**
     * A new weight counts as weighed today. Leaving it out keeps the earlier ones.
     *
     * @throws java.io.IOException if it could not be saved.
     */
    suspend fun setBody(body: BodyInfo)

    val details: Flow<PersonalDetails>

    /** @throws java.io.IOException if they could not be saved. */
    suspend fun setDetails(details: PersonalDetails)

    /** Whether the user has been asked about themselves, answered or not. */
    val isWelcomed: Flow<Boolean>

    /** @throws java.io.IOException if it could not be saved. */
    suspend fun setWelcomed()
}
