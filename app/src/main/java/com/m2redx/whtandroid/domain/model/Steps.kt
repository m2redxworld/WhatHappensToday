package com.m2redx.whtandroid.domain.model

/** Whether the steps on this phone can be read. */
enum class StepsAccess {
    /** The phone has no Health Connect, and cannot get it. */
    UNSUPPORTED,

    /** Health Connect has to be installed or updated first. */
    NEEDS_UPDATE,
    NOT_ALLOWED,
    ALLOWED,
}
