package com.m2redx.whtandroid.core.time

import java.time.Clock
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

interface CurrentTime {
    /** The time in the user's zone: immediately, then at the start of every minute. */
    val minutes: Flow<ZonedDateTime>
}

class SystemCurrentTime @Inject constructor(private val clock: Clock) : CurrentTime {
    override val minutes = flow {
        while (true) {
            val now = clock.instant().atZone(ZoneId.systemDefault())
            emit(now)
            val nextMinute = now.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
            delay(Duration.between(now, nextMinute).toMillis().coerceAtLeast(1))
        }
    }
}
