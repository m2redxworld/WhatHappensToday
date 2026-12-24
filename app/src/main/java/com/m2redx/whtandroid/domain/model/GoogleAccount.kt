package com.m2redx.whtandroid.domain.model

/** What Google tells the app when the user connects their account. */
data class GoogleAccount(
    val email: String,
    val name: String?,
    val firstName: String?,
    val photoUrl: String?,
)
