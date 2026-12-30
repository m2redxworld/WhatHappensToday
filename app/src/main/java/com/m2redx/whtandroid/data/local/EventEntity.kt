package com.m2redx.whtandroid.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventCategory
import com.m2redx.whtandroid.domain.model.EventType
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "events", indices = [Index("startAt"), Index("petId"), Index("medicineId")])
data class EventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String?,
    val type: EventType,
    val startAt: Long?,
    val endAt: Long?,
    val isAllDay: Boolean,
    val timezone: String,
    val recurrenceRule: String?,
    val reminderMinutesBefore: Int?,
    val isCompleted: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    // Events saved before there were categories get this one.
    @ColumnInfo(defaultValue = "GENERAL") val category: EventCategory,
    val petId: String? = null,
    val ringsAsAlarm: Boolean? = null,
    val medicineId: String? = null,
)

fun EventEntity.toDomain() = Event(
    id = id,
    title = title,
    description = description,
    type = type,
    startAt = startAt,
    endAt = endAt,
    isAllDay = isAllDay,
    timezone = timezone,
    recurrenceRule = recurrenceRule,
    reminderMinutesBefore = reminderMinutesBefore,
    isCompleted = isCompleted,
    createdAt = createdAt,
    updatedAt = updatedAt,
    category = category,
    petId = petId,
    ringsAsAlarm = ringsAsAlarm,
    medicineId = medicineId,
)

fun Event.toEntity() = EventEntity(
    id = id,
    title = title,
    description = description,
    type = type,
    startAt = startAt,
    endAt = endAt,
    isAllDay = isAllDay,
    timezone = timezone,
    recurrenceRule = recurrenceRule,
    reminderMinutesBefore = reminderMinutesBefore,
    isCompleted = isCompleted,
    createdAt = createdAt,
    updatedAt = updatedAt,
    category = category,
    petId = petId,
    ringsAsAlarm = ringsAsAlarm,
    medicineId = medicineId,
)
