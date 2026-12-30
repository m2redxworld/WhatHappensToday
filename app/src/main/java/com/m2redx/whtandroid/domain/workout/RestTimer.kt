package com.m2redx.whtandroid.domain.workout

import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tells the user that the rest is over, also when the app is closed by then. */
interface RestAlarm {

    /** Replaces the one set before. */
    fun set(at: Instant)

    fun cancel()
}

/** The rest between two sets. It goes on while other screens are open. */
@Singleton
class RestTimer @Inject constructor(private val alarm: RestAlarm, private val clock: Clock) {

    private val _endsAt = MutableStateFlow<Instant?>(null)

    /** Null when there is none. Can be in the past for a moment. */
    val endsAt: StateFlow<Instant?> = _endsAt.asStateFlow()

    fun start(seconds: Int) = endAt(clock.instant().plusSeconds(seconds.toLong()))

    /** Does nothing when the rest is over. */
    fun extend(seconds: Int) {
        _endsAt.value?.takeIf { it > clock.instant() }?.let { endAt(it.plusSeconds(seconds.toLong())) }
    }

    fun stop() {
        _endsAt.value = null
        alarm.cancel()
    }

    /** Called by the alarm. */
    fun onEnded() {
        // Another one may have been started just now.
        _endsAt.value?.let { if (it <= clock.instant()) _endsAt.value = null }
    }

    private fun endAt(at: Instant) {
        _endsAt.value = at
        alarm.set(at)
    }
}
