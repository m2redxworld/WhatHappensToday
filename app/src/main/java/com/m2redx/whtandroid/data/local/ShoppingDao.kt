package com.m2redx.whtandroid.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingDao {

    @Query("SELECT * FROM shopping_items WHERE eventId = :eventId AND epochDay = :epochDay ORDER BY isChecked, createdAt, id")
    fun observeItems(eventId: String, epochDay: Long): Flow<List<ShoppingItemEntity>>

    @Query(
        """
        SELECT * FROM shopping_items
        WHERE eventId = :eventId AND isChecked = 0 AND epochDay = (
            SELECT MAX(epochDay) FROM shopping_items
            WHERE eventId = :eventId AND epochDay < :epochDay AND epochDay != $ONE_OFF_DAY
        )
        ORDER BY createdAt, id
        """,
    )
    fun observeLeftovers(eventId: String, epochDay: Long): Flow<List<ShoppingItemEntity>>

    @Query(
        """
        SELECT eventId, epochDay, SUM(isChecked) AS checked, COUNT(*) AS total
        FROM shopping_items GROUP BY eventId, epochDay
        """,
    )
    fun observeProgress(): Flow<List<ShoppingProgressRow>>

    @Query("SELECT name FROM shopping_products ORDER BY timesAdded DESC, lastAddedAt DESC")
    fun observeProductNames(): Flow<List<String>>

    @Query("SELECT * FROM shopping_items WHERE eventId = :eventId AND epochDay = :epochDay")
    suspend fun findItems(eventId: String, epochDay: Long): List<ShoppingItemEntity>

    @Query("SELECT * FROM shopping_products WHERE `key` = :key")
    suspend fun findProduct(key: String): ShoppingProductEntity?

    @Upsert
    suspend fun upsertItem(item: ShoppingItemEntity)

    @Upsert
    suspend fun upsertProduct(product: ShoppingProductEntity)

    @Query("UPDATE shopping_items SET name = :name, quantity = :quantity, isChecked = :isChecked WHERE id = :id")
    suspend fun updateItem(id: String, name: String, quantity: String?, isChecked: Boolean)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun deleteItem(id: String)

    @Query("UPDATE shopping_items SET epochDay = :epochDay WHERE id IN (:ids)")
    suspend fun moveItems(ids: List<String>, epochDay: Long)

    /** Adds [item] unless [isSame] finds it on the list already, and counts [product] as added once more. */
    @Transaction
    suspend fun add(
        item: ShoppingItemEntity,
        product: ShoppingProductEntity,
        isSame: (ShoppingItemEntity) -> Boolean,
    ) {
        val existing = findItems(item.eventId, item.epochDay).firstOrNull(isSame)
        upsertItem(existing?.copy(isChecked = false, quantity = item.quantity ?: existing.quantity) ?: item)
        val timesAdded = findProduct(product.key)?.timesAdded ?: 0
        upsertProduct(product.copy(timesAdded = timesAdded + 1))
    }
}
