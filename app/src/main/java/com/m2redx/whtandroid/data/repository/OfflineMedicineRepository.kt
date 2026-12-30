package com.m2redx.whtandroid.data.repository

import com.m2redx.whtandroid.data.local.EventEntity
import com.m2redx.whtandroid.data.local.MedicineChange
import com.m2redx.whtandroid.data.local.MedicineDao
import com.m2redx.whtandroid.data.local.MedicineEntity
import com.m2redx.whtandroid.data.local.toDomain
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.Medicine
import com.m2redx.whtandroid.domain.model.RecurrenceRule
import com.m2redx.whtandroid.domain.repository.MedicineRepository
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class OfflineMedicineRepository @Inject constructor(
    private val dao: MedicineDao,
    private val clock: Clock,
) : MedicineRepository {

    override fun observeMedicines(): Flow<List<Medicine>> =
        combine(dao.observeMedicines(), dao.observeDoses()) { medicines, doses ->
            val byMedicine = doses.groupBy { it.medicineId }
            medicines.map { medicine ->
                val own = byMedicine[medicine.id].orEmpty()
                Medicine(
                    id = medicine.id,
                    name = medicine.name,
                    halvesPerDose = medicine.halvesPerDose,
                    remainingHalves = medicine.remainingHalves,
                    times = own.mapNotNull { it.localTime }.distinct().sorted(),
                    dosesPerWeek = own.sumOf { it.timesPerWeek },
                )
            }
        }

    override suspend fun saveMedicine(
        id: String,
        name: String,
        halvesPerDose: Int,
        remainingHalves: Int?,
        times: Set<LocalTime>,
    ) = dao.save(id) { existing, doses ->
        val now = clock.instant()
        val kept = doses.filter { it.localTime in times }
        val added = times - kept.mapNotNull { it.localTime }.toSet()
        MedicineChange(
            medicine = MedicineEntity(id, name, halvesPerDose, remainingHalves, existing?.createdAt ?: now.toEpochMilli()),
            // A title written by hand stays.
            doses = kept.filter { it.title == existing?.name && it.title != name }.map { it.copy(title = name) } +
                added.map { newDose(id, name, it, now) },
            removedDoseIds = (doses - kept.toSet()).map { it.id },
        )
    }

    override suspend fun addStock(id: String, halves: Int) = dao.addStock(id, halves)

    override suspend fun removeMedicine(id: String) = dao.deleteWithDoses(id)

    private fun newDose(medicineId: String, title: String, time: LocalTime, now: Instant): EventEntity {
        val zone = ZoneId.systemDefault()
        val today = now.atZone(zone)
        // Not for a time that has passed: nobody knows whether that dose was taken.
        val first = today.toLocalDate().let { if (it.atTime(time) > today.toLocalDateTime()) it else it.plusDays(1) }
        return EventEntity(
            id = UUID.randomUUID().toString(),
            title = title,
            description = null,
            type = EventType.ROUTINE,
            startAt = first.atTime(time).atZone(zone).toInstant().toEpochMilli(),
            endAt = null,
            isAllDay = false,
            timezone = zone.id,
            recurrenceRule = RecurrenceRule.Daily.toRRule(),
            reminderMinutesBefore = 0,
            isCompleted = false,
            createdAt = now.toEpochMilli(),
            updatedAt = now.toEpochMilli(),
            category = EventCategory.GENERAL,
            medicineId = medicineId,
        )
    }

    private val EventEntity.localTime: LocalTime?
        get() = startAt?.takeUnless { isAllDay }?.let { Instant.ofEpochMilli(it).atZone(ZoneId.of(timezone)).toLocalTime() }

    /** Rarer ones hardly count for how long a box lasts. */
    private val EventEntity.timesPerWeek: Int
        get() = when (val rule = toDomain().recurrence) {
            RecurrenceRule.Daily -> 7
            is RecurrenceRule.Weekly -> rule.days.size
            else -> 0
        }
}
