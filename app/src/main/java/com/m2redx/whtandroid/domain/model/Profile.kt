package com.m2redx.whtandroid.domain.model

/** The user, as they or their Google account describe them. For display only: it does not prove who they are. */
data class Profile(
    /** What the user typed, otherwise the name of the account. Null when neither is known. */
    val name: String?,
    /** For greetings. Null when unknown. */
    val firstName: String?,
    /** Null while no account is connected. */
    val email: String?,
    /** A file on this device, or null while there is no photo. */
    val photoPath: String?,
    /** Whether the user chose the photo, so it does not come from the account. */
    val isOwnPhoto: Boolean = false,
)
