package com.m2redx.whtandroid.domain.plan

import com.m2redx.whtandroid.domain.model.EventOccurrence

/** What was left open longer ago is no longer brought up. */
const val LEFTOVER_DAYS = 7L

/** Whether it still has to be done once its day has passed. What repeats has its own turn again. */
val EventOccurrence.isLeftover: Boolean
    get() = event.type.isCompletable && !isCompleted && event.recurrence == null
