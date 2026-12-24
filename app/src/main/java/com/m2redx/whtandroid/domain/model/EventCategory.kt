package com.m2redx.whtandroid.domain.model

/** What an event is about, when the app can help with it beyond a title and a time. */
enum class EventCategory {
    GENERAL,

    /** Has a shopping list. */
    SHOPPING,

    /** Has exercises with sets. */
    WORKOUT,
}
