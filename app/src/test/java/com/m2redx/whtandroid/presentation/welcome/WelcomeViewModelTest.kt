package com.m2redx.whtandroid.presentation.welcome

import android.app.Activity
import com.m2redx.whtandroid.core.account.SignInResult
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.GoogleAccount
import com.m2redx.whtandroid.testing.FakeGoogleSignIn
import com.m2redx.whtandroid.testing.FakeProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
class WelcomeViewModelTest {

    private val repository = FakeProfileRepository()
    private val signIn = FakeGoogleSignIn()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `saves the answers and leaves an unchanged account name alone`() = runTest {
        repository.connect(GoogleAccount("ada@example.com", "Ada Yılmaz", "Ada", null))
        val viewModel = WelcomeViewModel(repository, signIn)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.known.collect { } }
        assertEquals("Ada Yılmaz", viewModel.known.value?.name)

        viewModel.save("Ada Yılmaz", BodyInfo(heightCm = 170))

        assertEquals("ada@example.com", repository.profile.value?.email)
        assertEquals(170, repository.body.value.heightCm)
        assertTrue(repository.isWelcomed.value)
    }

    @Test
    fun `connecting fills in the name but does not end the welcome`() = runTest {
        val viewModel = WelcomeViewModel(repository, signIn)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.known.collect { } }

        viewModel.connectGoogle(Activity())
        assertTrue(viewModel.connection.value.isConnecting)
        signIn.result.complete(SignInResult.Success(GoogleAccount("ada@example.com", "Ada Yılmaz", "Ada", null)))

        assertEquals(KnownInfo("Ada Yılmaz", BodyInfo(), hasAccount = true), viewModel.known.value)
        assertFalse(viewModel.connection.value.isConnecting)
        assertFalse(repository.isWelcomed.value)
    }

    /** The same view model shows the welcome again after everything has been erased. */
    @Test
    fun `what was known before is not kept`() = runTest {
        repository.setOwnName("Ada")
        val viewModel = WelcomeViewModel(repository, signIn)
        val screen = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.known.collect { } }
        assertEquals("Ada", viewModel.known.value?.name)

        screen.cancel()
        advanceTimeBy(6_000)

        assertNull(viewModel.known.value)
    }

    @Test
    fun `skipping keeps everything empty and does not ask again`() = runTest {
        WelcomeViewModel(repository, signIn).skip()

        assertEquals(BodyInfo(), repository.body.value)
        assertTrue(repository.isWelcomed.value)
    }
}
