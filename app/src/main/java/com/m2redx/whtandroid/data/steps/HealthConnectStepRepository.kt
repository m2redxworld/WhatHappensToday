package com.m2redx.whtandroid.data.steps

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.m2redx.whtandroid.domain.model.StepsAccess
import com.m2redx.whtandroid.domain.repository.StepRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.Period
import javax.inject.Inject

/** What Health Connect asks the user for. */
val ReadStepsPermission: String = HealthPermission.getReadPermission(StepsRecord::class)

class HealthConnectStepRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : StepRepository {

    private val client by lazy { HealthConnectClient.getOrCreate(context) }

    override suspend fun getAccess(): StepsAccess = when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_UNAVAILABLE -> StepsAccess.UNSUPPORTED
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> StepsAccess.NEEDS_UPDATE
        else -> {
            val granted = client.permissionController.getGrantedPermissions()
            if (ReadStepsPermission in granted) StepsAccess.ALLOWED else StepsAccess.NOT_ALLOWED
        }
    }

    /** Asks for totals, because Health Connect then leaves out what a watch and the phone have both counted. */
    override suspend fun getSteps(from: LocalDate, to: LocalDate): Map<LocalDate, Long> {
        val request = AggregateGroupByPeriodRequest(
            metrics = setOf(StepsRecord.COUNT_TOTAL),
            timeRangeFilter = TimeRangeFilter.between(from.atStartOfDay(), to.plusDays(1).atStartOfDay()),
            timeRangeSlicer = Period.ofDays(1),
        )
        return client.aggregateGroupByPeriod(request)
            .mapNotNull { day -> day.result[StepsRecord.COUNT_TOTAL]?.let { day.startTime.toLocalDate() to it } }
            .toMap()
    }
}
