package com.m2redx.whtandroid.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.m2redx.whtandroid.domain.model.ShoppingItem

/** @property epochDay day of a recurring event, or [ONE_OFF_DAY]. */
@Entity(
    tableName = "shopping_items",
    indices = [Index("eventId", "epochDay")],
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ShoppingItemEntity(
    @PrimaryKey val id: String,
    val eventId: String,
    val epochDay: Long,
    val name: String,
    val quantity: String?,
    val isChecked: Boolean,
    val createdAt: Long,
)

/** Stands for "no particular day". A key cannot be null, and the real day 0 is in 1970. */
const val ONE_OFF_DAY = 0L

fun ShoppingItemEntity.toDomain() = ShoppingItem(id = id, name = name, quantity = quantity, isChecked = isChecked)

/** Every product the user has put on a list. Stays when the list is deleted, for suggestions. */
@Entity(tableName = "shopping_products")
data class ShoppingProductEntity(
    @PrimaryKey val key: String,
    val name: String,
    val timesAdded: Int,
    val lastAddedAt: Long,
)

/** Result of a query, not a table. */
data class ShoppingProgressRow(val eventId: String, val epochDay: Long, val checked: Int, val total: Int)
