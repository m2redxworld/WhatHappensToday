package com.m2redx.whtandroid.domain.model

enum class EventType(
    /** Events such as meetings simply pass; everything else is something the user gets done. */
    val isCompletable: Boolean,
) {
    EVENT(isCompletable = false),
    TASK(isCompletable = true),
    ROUTINE(isCompletable = true),
    REMINDER(isCompletable = true),
}
