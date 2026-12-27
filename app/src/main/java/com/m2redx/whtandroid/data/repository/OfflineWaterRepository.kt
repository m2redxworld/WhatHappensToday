package com.m2redx.whtandroid.data.repository

import com.m2redx.whtandroid.data.local.WaterDao
import com.m2redx.whtandroid.domain.repository.WaterRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class OfflineWaterRepository @Inject constructor(private val dao: WaterDao) : WaterRepository {

    override fun observeGlasses(from: LocalDate, to: LocalDate): Flow<Map<LocalDate, Int>> =
        dao.observe(from.toEpochDay(), to.toEpochDay())
            .map { days -> days.associate { LocalDate.ofEpochDay(it.epochDay) to it.glasses } }

    override suspend fun addGlasses(date: LocalDate, glasses: Int) = dao.add(date.toEpochDay(), glasses)
}
