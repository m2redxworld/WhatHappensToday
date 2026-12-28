package com.m2redx.whtandroid.presentation.account

import android.app.Activity
import android.util.Log
import androidx.annotation.StringRes
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.account.GoogleSignIn
import com.m2redx.whtandroid.core.account.SignInResult
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ConnectionState(
    /** False in builds that cannot sign in. */
    val canConnect: Boolean = false,
    val isConnecting: Boolean = false,
    @param:StringRes val error: Int? = null,
)

/** Connects the Google account that the user picks, for every screen that offers it. */
class GoogleConnection(
    private val googleSignIn: GoogleSignIn,
    private val profileRepository: ProfileRepository,
) {
    private val _state = MutableStateFlow(ConnectionState(canConnect = googleSignIn.isAvailable))
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    /** @param activity only used while the account chooser is open. */
    suspend fun connect(activity: Activity) {
        if (_state.value.isConnecting) return
        _state.update { it.copy(isConnecting = true, error = null) }
        var error: Int? = null
        try {
            when (val result = googleSignIn.chooseAccount(activity)) {
                is SignInResult.Success -> profileRepository.connect(result.account)
                SignInResult.Cancelled -> Unit
                SignInResult.NoAccount -> error = R.string.settings_google_no_account
                SignInResult.Failed -> error = R.string.settings_google_failed
            }
        } catch (e: IOException) {
            Log.e(TAG, "Could not save the profile", e)
            error = R.string.settings_google_failed
        } finally {
            _state.update { it.copy(isConnecting = false, error = error) }
        }
    }

    private companion object {
        const val TAG = "GoogleConnection"
    }
}
