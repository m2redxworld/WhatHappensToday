package com.m2redx.whtandroid.domain.speech

import kotlinx.coroutines.flow.Flow

/** Turns Turkish speech into text. Call it from the main thread, one session at a time. */
interface SpeechTranscriber {

    /**
     * Listens while collected and completes when the speaker is done or something fails.
     * Cancelling the collection closes the microphone immediately.
     */
    fun listen(): Flow<SpeechEvent>

    /** Stops listening but lets [listen] deliver the text for what was already said. */
    fun finish()
}

sealed interface SpeechEvent {
    /** The microphone is open. */
    data object Ready : SpeechEvent

    /** @property value loudness from 0 to 1. */
    data class Level(val value: Float) : SpeechEvent

    /** Everything heard so far in this session; replaces the text of earlier events. */
    data class Text(val value: String) : SpeechEvent

    data class Failed(val reason: SpeechFailure) : SpeechEvent
}

enum class SpeechFailure {
    NOTHING_HEARD,
    NO_CONNECTION,
    NO_PERMISSION,
    LANGUAGE_UNAVAILABLE,

    /** The device has no speech recogniser at all. */
    UNAVAILABLE,
    OTHER,
}
