package com.m2redx.whtandroid.data.repository

import com.m2redx.whtandroid.data.local.WeightDao
import com.m2redx.whtandroid.data.local.WeightEntity
import com.m2redx.whtandroid.domain.model.WeightEntry
import com.m2redx.whtandroid.domain.repository.WeightRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class OfflineWeightRepository @Inject constructor(private val dao: WeightDao) : WeightRepository {

    override fun observeWeights(): Flow<List<WeightEntry>> =
        dao.observeWeights().map { rows -> rows.map { WeightEntry(LocalDate.ofEpochDay(it.epochDay), it.kilograms) } }

    override suspend fun setWeight(date: LocalDate, kilograms: Double) =
        dao.upsert(WeightEntity(date.toEpochDay(), kilograms))

    override suspend fun removeWeight(date: LocalDate) = dao.delete(date.toEpochDay())
}
