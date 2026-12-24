package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.Period
import kotlinx.coroutines.flow.Flow

/** @property isOn off until the user asks for it. The periods are kept when it is turned off again. */
data class CycleSettings(val isOn: Boolean = false, val reminds: Boolean = true)

interface CycleRepository {

    val settings: Flow<CycleSettings>

    suspend fun setSettings(settings: CycleSettings)

    /** Newest first. */
    fun observePeriods(): Flow<List<Period>>

    /** @param replaced what [period] was before it was edited, if it is not new. */
    suspend fun savePeriod(period: Period, replaced: Period? = null)

    suspend fun removePeriod(period: Period)

    suspend fun removeAll()
}
