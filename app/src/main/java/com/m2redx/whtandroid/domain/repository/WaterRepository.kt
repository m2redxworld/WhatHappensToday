package com.m2redx.whtandroid.domain.repository

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** Glasses of water, counted by hand or by completing a plan to drink. */
interface WaterRepository {

    /** Glasses by day, from [from] to [to], both inclusive. Days without any may be missing. */
    fun observeGlasses(from: LocalDate, to: LocalDate): Flow<Map<LocalDate, Int>>

    /** @param glasses negative to take away; a day never gets below zero. */
    suspend fun addGlasses(date: LocalDate, glasses: Int)
}
