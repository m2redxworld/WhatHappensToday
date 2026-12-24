package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.DayRhythm
import kotlinx.coroutines.flow.Flow

/** What suggestions are based on, and how they were answered. Every change can throw a java.io.IOException. */
interface SuggestionRepository {

    val rhythm: Flow<DayRhythm>

    suspend fun setRhythm(rhythm: DayRhythm)

    /** Keys of the suggestions the user agreed to. */
    val accepted: Flow<Set<String>>

    suspend fun accept(key: String)

    /** Keys of the suggestions the user does not want to see. */
    val dismissed: Flow<Set<String>>

    suspend fun dismiss(key: String)

    suspend fun restoreDismissed()
}
