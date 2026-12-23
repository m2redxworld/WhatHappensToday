package com.m2redx.whtandroid.presentation.capture

import com.m2redx.whtandroid.domain.speech.SpeechEvent
import com.m2redx.whtandroid.domain.speech.SpeechFailure
import com.m2redx.whtandroid.domain.speech.SpeechTranscriber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CaptureViewModelTest {

    private val transcriber = FakeTranscriber()
    private val viewModel by lazy { CaptureViewModel(transcriber) }
    private val state get() = viewModel.uiState.value

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `speech becomes text and the timer runs only while listening`() = runTest {
        viewModel.startListening()
        assertEquals(CapturePhase.STARTING, state.phase)

        transcriber.send(SpeechEvent.Ready)
        assertEquals(CapturePhase.LISTENING, state.phase)
        advanceTimeBy(2_500)
        transcriber.send(SpeechEvent.Text("yarın"), SpeechEvent.Text("yarın dişçi"))

        viewModel.finishListening()
        assertTrue(transcriber.isFinishing)
        assertEquals(CapturePhase.FINISHING, state.phase)
        transcriber.send(SpeechEvent.Text("yarın dişçi var"))
        transcriber.end()

        assertEquals(CaptureUiState(CapturePhase.IDLE, "yarın dişçi var", elapsedSeconds = 2), state)
    }

    @Test
    fun `second recording is added after the first`() = runTest {
        viewModel.setText("süt al")
        viewModel.startListening()
        transcriber.send(SpeechEvent.Ready, SpeechEvent.Text("ve"), SpeechEvent.Text("ve ekmek"))

        assertEquals("süt al ve ekmek", state.text)

        // runTest waits for all scheduled work, and the timer never ends while listening.
        viewModel.cancelListening()
    }

    @Test
    fun `typing closes the microphone, so later words cannot overwrite it`() = runTest {
        viewModel.startListening()
        transcriber.send(SpeechEvent.Ready, SpeechEvent.Text("yanlış"))

        viewModel.setText("doğru")

        assertTrue(transcriber.isClosed)
        assertEquals(CaptureUiState(text = "doğru"), state.copy(elapsedSeconds = 0))
    }

    @Test
    fun `silence is reported only when nothing was heard`() = runTest {
        viewModel.startListening()
        transcriber.send(SpeechEvent.Failed(SpeechFailure.NOTHING_HEARD))
        transcriber.end()
        assertEquals(SpeechFailure.NOTHING_HEARD, state.failure)
        assertEquals(CapturePhase.IDLE, state.phase)

        viewModel.startListening()
        assertNull(state.failure)
        transcriber.send(SpeechEvent.Text("süt"), SpeechEvent.Failed(SpeechFailure.NOTHING_HEARD))
        assertNull(state.failure)
        assertEquals("süt", state.text)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private class FakeTranscriber : SpeechTranscriber {
    private var events = Channel<SpeechEvent>(Channel.UNLIMITED)
    var isFinishing = false
        private set

    /** Consuming a channel as a flow cancels it when the collector stops. */
    val isClosed get() = events.isClosedForSend

    override fun listen() = Channel<SpeechEvent>(Channel.UNLIMITED).also { events = it }.consumeAsFlow()

    override fun finish() {
        isFinishing = true
    }

    fun send(vararg newEvents: SpeechEvent) = newEvents.forEach { events.trySend(it).getOrThrow() }

    fun end() = events.close()
}
