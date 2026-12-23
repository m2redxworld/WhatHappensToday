package com.m2redx.whtandroid.presentation.capture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.domain.speech.SpeechEvent
import com.m2redx.whtandroid.domain.speech.SpeechFailure
import com.m2redx.whtandroid.domain.speech.SpeechTranscriber
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CapturePhase {
    IDLE,

    /** The microphone is not open yet, so nothing said now is heard. */
    STARTING,
    LISTENING,

    /** The microphone is closed and the last words are being turned into text. */
    FINISHING,
}

data class CaptureUiState(
    val phase: CapturePhase = CapturePhase.IDLE,
    val text: String = "",
    val elapsedSeconds: Int = 0,
    val level: Float = 0f,
    val failure: SpeechFailure? = null,
)

@HiltViewModel
class CaptureViewModel @Inject constructor(
    private val transcriber: SpeechTranscriber,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaptureUiState())
    val uiState: StateFlow<CaptureUiState> = _uiState.asStateFlow()

    private var session: Job? = null

    /** Starts listening. What is said is added after the text that is already there. */
    fun startListening() {
        session?.cancel()
        val earlierText = _uiState.value.text.trim()
        _uiState.value = CaptureUiState(phase = CapturePhase.STARTING, text = earlierText)

        session = viewModelScope.launch {
            var timer: Job? = null
            transcriber.listen().collect { event ->
                when (event) {
                    SpeechEvent.Ready -> {
                        _uiState.update { it.copy(phase = CapturePhase.LISTENING) }
                        timer = launch { countSeconds() }
                    }
                    is SpeechEvent.Level -> _uiState.update { it.copy(level = event.value) }
                    is SpeechEvent.Text -> _uiState.update { it.copy(text = "$earlierText ${event.value}".trim()) }
                    is SpeechEvent.Failed -> _uiState.update { state ->
                        // Some services report "nothing heard" after the last words; the text is still good.
                        val heardSomething = state.text != earlierText
                        val isHarmless = event.reason == SpeechFailure.NOTHING_HEARD && heardSomething
                        state.copy(failure = event.reason.takeUnless { isHarmless })
                    }
                }
            }
            timer?.cancel()
            _uiState.update { it.copy(phase = CapturePhase.IDLE, level = 0f) }
        }
    }

    /** Closes the microphone and waits for the last words. */
    fun finishListening() {
        if (_uiState.value.phase != CapturePhase.LISTENING) return cancelListening()
        _uiState.update { it.copy(phase = CapturePhase.FINISHING, level = 0f) }
        transcriber.finish()
    }

    /** Closes the microphone and keeps the text as it is now. */
    fun cancelListening() {
        session?.cancel()
        session = null
        _uiState.update { it.copy(phase = CapturePhase.IDLE, level = 0f) }
    }

    fun setText(text: String) {
        // Otherwise the next words heard would overwrite the correction.
        cancelListening()
        _uiState.update { it.copy(text = text, failure = null) }
    }

    fun onPermissionDenied() = _uiState.update { it.copy(failure = SpeechFailure.NO_PERMISSION) }

    private suspend fun countSeconds() {
        while (true) {
            delay(1_000)
            if (_uiState.value.phase != CapturePhase.LISTENING) return
            _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
        }
    }
}
