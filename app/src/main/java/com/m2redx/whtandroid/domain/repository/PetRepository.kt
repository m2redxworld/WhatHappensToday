package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.Pet
import kotlinx.coroutines.flow.Flow

/** The care of a pet is planned with ordinary events that carry its ID. */
interface PetRepository {

    /** In the order they were added. */
    fun observePets(): Flow<List<Pet>>

    /** The events that care for the pet, in the order they were added. */
    fun observeCares(petId: String): Flow<List<Event>>

    /** Adds the pet, or changes the one with the same ID. A new name is also used in the titles of its events. */
    suspend fun savePet(pet: Pet)

    /** Also removes the events that care for it. */
    suspend fun removePet(id: String)
}
