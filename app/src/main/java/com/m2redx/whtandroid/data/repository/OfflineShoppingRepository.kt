package com.m2redx.whtandroid.data.repository

import com.m2redx.whtandroid.data.local.ONE_OFF_DAY
import com.m2redx.whtandroid.data.local.ShoppingDao
import com.m2redx.whtandroid.data.local.ShoppingItemEntity
import com.m2redx.whtandroid.data.local.ShoppingProductEntity
import com.m2redx.whtandroid.data.local.toDomain
import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.ListProgress
import com.m2redx.whtandroid.domain.model.ShoppingItem
import com.m2redx.whtandroid.domain.repository.ShoppingRepository
import com.m2redx.whtandroid.domain.shopping.productKey
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class OfflineShoppingRepository @Inject constructor(
    private val dao: ShoppingDao,
    private val clock: Clock,
) : ShoppingRepository {

    override fun observeItems(day: EventDay): Flow<List<ShoppingItem>> =
        dao.observeItems(day.eventId, day.epochDay).map { items -> items.map { it.toDomain() } }

    override fun observeLeftovers(day: EventDay): Flow<List<ShoppingItem>> =
        if (day.date == null) {
            flowOf(emptyList())
        } else {
            dao.observeLeftovers(day.eventId, day.epochDay).map { items -> items.map { it.toDomain() } }
        }

    override fun observeProgress(): Flow<Map<EventDay, ListProgress>> = dao.observeProgress().map { rows ->
        rows.associate { row ->
            val date = row.epochDay.takeIf { it != ONE_OFF_DAY }?.let(LocalDate::ofEpochDay)
            EventDay(row.eventId, date) to ListProgress(row.checked, row.total)
        }
    }

    override fun observeFrequentProducts(): Flow<List<String>> = dao.observeProductNames()

    override suspend fun addItem(day: EventDay, name: String, quantity: String?) {
        val now = clock.millis()
        val key = productKey(name)
        dao.add(
            item = ShoppingItemEntity(
                id = UUID.randomUUID().toString(),
                eventId = day.eventId,
                epochDay = day.epochDay,
                name = name,
                quantity = quantity,
                isChecked = false,
                createdAt = now,
            ),
            product = ShoppingProductEntity(key = key, name = name, timesAdded = 0, lastAddedAt = now),
            isSame = { productKey(it.name) == key },
        )
    }

    override suspend fun updateItem(item: ShoppingItem) =
        dao.updateItem(item.id, item.name, item.quantity, item.isChecked)

    override suspend fun removeItem(id: String) = dao.deleteItem(id)

    override suspend fun moveItems(ids: List<String>, day: EventDay) = dao.moveItems(ids, day.epochDay)

    private val EventDay.epochDay: Long get() = date?.toEpochDay() ?: ONE_OFF_DAY
}
