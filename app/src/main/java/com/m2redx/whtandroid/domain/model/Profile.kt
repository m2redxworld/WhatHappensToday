package com.m2redx.whtandroid.domain.model

/** The user, as their Google account describes them. For display only: it does not prove who they are. */
data class Profile(
    val name: String,
    /** For greetings. Null if the account does not have one. */
    val firstName: String?,
    val email: String,
    /** A file on this device, or null while there is no photo. */
    val photoPath: String?,
)
