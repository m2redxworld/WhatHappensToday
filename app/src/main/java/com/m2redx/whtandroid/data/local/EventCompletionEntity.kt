package com.m2redx.whtandroid.data.local

import androidx.room.Entity
import androidx.room.ForeignKey

/** One completed day of a recurring event. No row means that day is still open. */
@Entity(
    tableName = "event_completions",
    primaryKeys = ["eventId", "scheduledEpochDay"],
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class EventCompletionEntity(
    val eventId: String,
    val scheduledEpochDay: Long,
)
