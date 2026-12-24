package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.WeightEntry
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface WeightRepository {

    /** Oldest first, at most one for each day. */
    fun observeWeights(): Flow<List<WeightEntry>>

    /** Replaces what was entered for that day before. */
    suspend fun setWeight(date: LocalDate, kilograms: Double)

    suspend fun removeWeight(date: LocalDate)
}
