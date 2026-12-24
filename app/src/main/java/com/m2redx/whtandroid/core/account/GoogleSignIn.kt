package com.m2redx.whtandroid.core.account

import android.app.Activity
import com.m2redx.whtandroid.domain.model.GoogleAccount

/** Google's own account chooser. The app never sees a password. */
interface GoogleSignIn {

    /** False in builds without a Google client ID, where signing in cannot work. */
    val isAvailable: Boolean

    /** @param activity shows the chooser on top of itself. */
    suspend fun chooseAccount(activity: Activity): SignInResult

    /** Makes the chooser ask again next time instead of remembering the last account. */
    suspend fun forgetAccount()
}

sealed interface SignInResult {
    data class Success(val account: GoogleAccount) : SignInResult
    data object Cancelled : SignInResult

    /** There is no Google account on the device to choose. */
    data object NoAccount : SignInResult
    data object Failed : SignInResult
}
