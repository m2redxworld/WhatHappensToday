package com.m2redx.whtandroid.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.m2redx.whtandroid.domain.model.ShoppingItem
import kotlinx.serialization.Serializable

/** @property epochDay day of a recurring event, or [ONE_OFF_DAY]. */
@Serializable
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

fun ShoppingItemEntity.toDomain() = ShoppingItem(id = id, name = name, quantity = quantity, isChecked = isChecked)

/** Every product the user has put on a list. Stays when the list is deleted, for suggestions. */
@Serializable
@Entity(tableName = "shopping_products")
data class ShoppingProductEntity(
    @PrimaryKey val key: String,
    val name: String,
    val timesAdded: Int,
    val lastAddedAt: Long,
)

/** Result of a query, not a table. */
data class ShoppingProgressRow(val eventId: String, val epochDay: Long, val checked: Int, val total: Int)
