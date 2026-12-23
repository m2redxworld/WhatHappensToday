package com.m2redx.whtandroid.data.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.m2redx.whtandroid.core.time.TurkishLocale
import com.m2redx.whtandroid.domain.speech.SpeechEvent
import com.m2redx.whtandroid.domain.speech.SpeechFailure
import com.m2redx.whtandroid.domain.speech.SpeechTranscriber
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Uses the speech service the user has chosen on their device. The app itself stores no audio, but
 * the service may send it to its own servers.
 */
class AndroidSpeechTranscriber @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : SpeechTranscriber {

    private var activeRecognizer: SpeechRecognizer? = null

    override fun listen(): Flow<SpeechEvent> = callbackFlow {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            send(SpeechEvent.Failed(SpeechFailure.UNAVAILABLE))
            close()
            return@callbackFlow
        }

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer.setRecognitionListener(
            object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    trySend(SpeechEvent.Ready)
                }

                override fun onRmsChanged(rmsdB: Float) {
                    trySend(SpeechEvent.Level((rmsdB / LOUD_DB).coerceIn(0f, 1f)))
                }

                override fun onPartialResults(partialResults: Bundle?) = sendText(partialResults)

                override fun onResults(results: Bundle?) {
                    sendText(results)
                    close()
                }

                override fun onError(error: Int) {
                    Log.w(TAG, "Speech recognition failed with code $error")
                    trySend(SpeechEvent.Failed(error.toFailure()))
                    close()
                }

                private fun sendText(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!text.isNullOrBlank()) trySend(SpeechEvent.Text(text))
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            },
        )
        recognizer.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, TurkishLocale.toLanguageTag())
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true),
        )
        activeRecognizer = recognizer

        awaitClose {
            recognizer.destroy()
            if (activeRecognizer === recognizer) activeRecognizer = null
        }
    }

    override fun finish() {
        activeRecognizer?.stopListening()
    }

    private fun Int.toFailure() = when (this) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SpeechFailure.NOTHING_HEARD
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> SpeechFailure.NO_CONNECTION
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SpeechFailure.NO_PERMISSION
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
            SpeechFailure.LANGUAGE_UNAVAILABLE
        else -> SpeechFailure.OTHER
    }

    private companion object {
        const val TAG = "SpeechTranscriber"

        /** Recognisers report roughly -2 to 10 dB. */
        const val LOUD_DB = 10f
    }
}
