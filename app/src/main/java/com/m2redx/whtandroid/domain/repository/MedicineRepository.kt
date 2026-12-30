package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.Medicine
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow

/** Taking a medicine is planned with ordinary events that carry its ID. Completing one uses up a dose. */
interface MedicineRepository {

    /** In the order they were added. */
    fun observeMedicines(): Flow<List<Medicine>>

    /**
     * Adds the medicine, or changes the one with the same [id]. Its events follow: a new time gets a daily one, and a
     * time that is no longer there loses its event.
     */
    suspend fun saveMedicine(id: String, name: String, halvesPerDose: Int, remainingHalves: Int?, times: Set<LocalTime>)

    /** A new box. Does nothing when what is left is not counted. */
    suspend fun addStock(id: String, halves: Int)

    /** Also removes its events. */
    suspend fun removeMedicine(id: String)
}
