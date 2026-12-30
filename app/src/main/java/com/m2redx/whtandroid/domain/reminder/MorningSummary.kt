package com.m2redx.whtandroid.domain.reminder

import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.Medicine
import com.m2redx.whtandroid.domain.plan.LEFTOVER_DAYS
import com.m2redx.whtandroid.domain.plan.PlanReader
import com.m2redx.whtandroid.domain.plan.isLeftover
import com.m2redx.whtandroid.domain.repository.MedicineRepository
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * What the day holds, in one notification.
 *
 * @property plans how many are still open today.
 * @property next the first one ahead that has a time.
 * @property leftovers how many were not done on earlier days.
 * @property runningLow medicines that are almost used up.
 */
data class MorningSummary(
    val plans: Int,
    val next: EventOccurrence?,
    val leftovers: Int,
    val runningLow: List<Medicine> = emptyList(),
) {
    val isEmpty: Boolean get() = plans == 0 && leftovers == 0 && runningLow.isEmpty()
}

class MorningSummaryReader @Inject constructor(
    private val planReader: PlanReader,
    private val medicineRepository: MedicineRepository,
) {
    suspend fun read(now: ZonedDateTime): MorningSummary {
        val today = now.toLocalDate()
        val occurrences = planReader.observeOccurrences(today.minusDays(LEFTOVER_DAYS), today, now.zone).first()
            // Others may see the notification.
            .filter { it.event.id != CycleReminder.EVENT_ID }
        val open = occurrences.filter { it.date == today && !it.isCompleted }
        return MorningSummary(
            plans = open.size,
            next = open.filter { it.startAt != null && it.startAt >= now.toInstant() }.minByOrNull { it.startAt!! },
            leftovers = occurrences.count { it.date < today && it.isLeftover },
            runningLow = medicineRepository.observeMedicines().first().filter { it.isRunningLow },
        )
    }
}
