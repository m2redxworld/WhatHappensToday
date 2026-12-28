package com.m2redx.whtandroid.presentation.welcome

import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.account.GoogleSignIn
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import com.m2redx.whtandroid.presentation.account.ConnectionState
import com.m2redx.whtandroid.presentation.account.GoogleConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What is known already, for people who used the app before it asked. */
data class KnownInfo(val name: String, val body: BodyInfo, val hasAccount: Boolean = false)

/** Asks once who the user is. The screen goes away as soon as the answer has been saved. */
@HiltViewModel
class WelcomeViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    googleSignIn: GoogleSignIn,
) : ViewModel() {

    private val googleConnection = GoogleConnection(googleSignIn, profileRepository)
    val connection: StateFlow<ConnectionState> = googleConnection.state

    /** Null while loading. Not kept for later, because everything may have been erased by then. */
    val known: StateFlow<KnownInfo?> =
        combine(profileRepository.profile, profileRepository.body) { profile, body ->
            KnownInfo(profile?.name.orEmpty(), body, hasAccount = profile?.email != null)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), null)

    private val _hasFailed = MutableStateFlow(false)
    val hasFailed: StateFlow<Boolean> = _hasFailed.asStateFlow()

    /** @param activity only used while the account chooser is open. */
    fun connectGoogle(activity: Activity) {
        viewModelScope.launch { googleConnection.connect(activity) }
    }

    fun save(name: String, body: BodyInfo) = finishAfter {
        val newName = name.trim()
        // The name of the account stays the account's unless it was changed.
        if (newName.isNotEmpty() && newName != known.value?.name) profileRepository.setOwnName(newName)
        profileRepository.setBody(body)
    }

    fun skip() = finishAfter {}

    fun onFailureShown() {
        _hasFailed.value = false
    }

    private fun finishAfter(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
                profileRepository.setWelcomed()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not save the first answers", e)
                _hasFailed.value = true
            }
        }
    }

    private companion object {
        const val TAG = "WelcomeViewModel"
    }
}
