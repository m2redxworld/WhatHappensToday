package com.m2redx.whtandroid.data.profile

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.m2redx.whtandroid.BuildConfig
import com.m2redx.whtandroid.core.account.GoogleSignIn
import com.m2redx.whtandroid.core.account.SignInResult
import com.m2redx.whtandroid.domain.model.GoogleAccount
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class CredentialGoogleSignIn @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : GoogleSignIn {

    private val credentialManager by lazy { CredentialManager.create(context) }

    override val isAvailable = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotEmpty()

    override suspend fun chooseAccount(activity: Activity): SignInResult {
        // No nonce: the token is not sent to a server. It is only read for the name and photo, and not kept.
        val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                GoogleIdTokenCredential.createFrom(credential.data).toResult()
            } else {
                Log.e(TAG, "Unexpected credential type ${credential.type}")
                SignInResult.Failed
            }
        } catch (e: GetCredentialCancellationException) {
            // Google also reports some setup mistakes this way, such as an unknown signing key.
            Log.w(TAG, "Sign-in was cancelled", e)
            SignInResult.Cancelled
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No account to sign in with", e)
            SignInResult.NoAccount
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Could not sign in", e)
            SignInResult.Failed
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(TAG, "Could not read the account", e)
            SignInResult.Failed
        }
    }

    override suspend fun forgetAccount() {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: ClearCredentialException) {
            // The profile is already gone from the app; only the chooser may still remember the account.
            Log.w(TAG, "Could not reset the account chooser", e)
        }
    }

    private fun GoogleIdTokenCredential.toResult(): SignInResult {
        val email = email
        if (email == null) {
            Log.e(TAG, "Google did not share the account's address")
            return SignInResult.Failed
        }
        return SignInResult.Success(GoogleAccount(email, displayName, givenName, profilePictureUri?.toString()))
    }

    private companion object {
        const val TAG = "GoogleSignIn"
    }
}
