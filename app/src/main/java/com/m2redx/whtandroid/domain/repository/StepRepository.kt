package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.StepsAccess
import java.time.LocalDate

/** Reads the steps the phone and its apps have counted. They are never changed or stored. */
interface StepRepository {

    suspend fun getAccess(): StepsAccess

    /**
     * Steps from [from] to [to], both inclusive. Days without any are missing. Needs [StepsAccess.ALLOWED], and only
     * reaches back about 30 days.
     */
    suspend fun getSteps(from: LocalDate, to: LocalDate): Map<LocalDate, Long>
}
