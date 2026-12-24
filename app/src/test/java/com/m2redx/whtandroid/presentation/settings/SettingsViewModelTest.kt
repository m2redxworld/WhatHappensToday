package com.m2redx.whtandroid.presentation.settings

import android.app.Activity
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.account.GoogleSignIn
import com.m2redx.whtandroid.core.account.SignInResult
import com.m2redx.whtandroid.domain.model.GoogleAccount
import com.m2redx.whtandroid.testing.FakeDeviceCalendarRepository
import com.m2redx.whtandroid.testing.FakeProfileRepository
import com.m2redx.whtandroid.testing.FakeReminderNotifier
import com.m2redx.whtandroid.testing.FakeSettingsRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val signIn = FakeGoogleSignIn()
    private val viewModel by lazy {
        SettingsViewModel(
            FakeSettingsRepository(), FakeDeviceCalendarRepository(), FakeProfileRepository(), signIn, FakeReminderNotifier(),
        )
    }
    private val account get() = viewModel.uiState.value.account

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `chosen account becomes the profile until it is disconnected`() = runTest {
        observeState()

        viewModel.connectGoogle(Activity())
        assertTrue(account.isConnecting)
        signIn.result.complete(SignInResult.Success(GoogleAccount("ada@example.com", "Ada Yılmaz", "Ada", null)))

        assertEquals("Ada Yılmaz", account.profile?.name)
        assertFalse(account.isConnecting)

        viewModel.disconnectGoogle()

        assertNull(account.profile)
        assertTrue(signIn.isForgotten)
    }

    @Test
    fun `failure is shown, but closing the chooser is not a failure`() = runTest {
        observeState()

        viewModel.connectGoogle(Activity())
        signIn.result.complete(SignInResult.Failed)
        assertEquals(AccountUiState(canConnect = true, error = R.string.settings_google_failed), account)

        signIn.result = CompletableDeferred(SignInResult.Cancelled)
        viewModel.connectGoogle(Activity())
        assertEquals(AccountUiState(canConnect = true), account)
    }

    private fun TestScope.observeState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private class FakeGoogleSignIn : GoogleSignIn {
        var result = CompletableDeferred<SignInResult>()
        var isForgotten = false
        override val isAvailable = true

        override suspend fun chooseAccount(activity: Activity) = result.await()

        override suspend fun forgetAccount() {
            isForgotten = true
        }
    }
}
