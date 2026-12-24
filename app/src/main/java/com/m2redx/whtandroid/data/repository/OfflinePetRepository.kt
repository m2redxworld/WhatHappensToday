package com.m2redx.whtandroid.data.repository

import com.m2redx.whtandroid.data.local.PetDao
import com.m2redx.whtandroid.data.local.PetEntity
import com.m2redx.whtandroid.data.local.toDomain
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.Pet
import com.m2redx.whtandroid.domain.repository.PetRepository
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class OfflinePetRepository @Inject constructor(private val dao: PetDao, private val clock: Clock) : PetRepository {

    override fun observePets(): Flow<List<Pet>> = dao.observePets().map { rows -> rows.map { it.toDomain() } }

    override fun observeCares(petId: String): Flow<List<Event>> =
        dao.observeCares(petId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun savePet(pet: Pet) =
        dao.save(PetEntity(pet.id, pet.name, pet.kind, createdAt = clock.millis()))

    override suspend fun removePet(id: String) = dao.deleteWithCares(id)
}
