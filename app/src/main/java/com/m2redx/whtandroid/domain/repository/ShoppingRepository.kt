package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.model.ListProgress
import com.m2redx.whtandroid.domain.model.ShoppingItem
import kotlinx.coroutines.flow.Flow

interface ShoppingRepository {

    /** Open items first; otherwise in the order they were added. */
    fun observeItems(day: EventDay): Flow<List<ShoppingItem>>

    /** What was left open on the last list before [day]. Always empty for one-off events. */
    fun observeLeftovers(day: EventDay): Flow<List<ShoppingItem>>

    /** Only has the lists that contain something. */
    fun observeProgress(): Flow<Map<EventDay, ListProgress>>

    /** Names of everything the user has ever put on a list, most frequent first. */
    fun observeFrequentProducts(): Flow<List<String>>

    /** If the product is on the list already, that item is opened again and gets the new [quantity], if any. */
    suspend fun addItem(day: EventDay, name: String, quantity: String?)

    suspend fun updateItem(item: ShoppingItem)

    suspend fun removeItem(id: String)

    /** Takes the items off their list and puts them on the one of [day]. */
    suspend fun moveItems(ids: List<String>, day: EventDay)
}
