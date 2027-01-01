package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.model.ListInvite
import com.m2redx.whtandroid.domain.model.SharedListState
import com.m2redx.whtandroid.domain.model.ShoppingItem
import java.io.IOException
import kotlinx.coroutines.flow.Flow

/**
 * The one list the user shares with others. Its items can be changed without a connection, and are sent later.
 *
 * Everything about who is on the list needs a connection, and throws [NoConnectionException] without one.
 */
interface SharedListRepository {

    /** False in builds that do not know a server. */
    val isAvailable: Boolean

    fun observe(): Flow<SharedListState>

    /** @param name what the others see. */
    suspend fun create(name: String)

    /** Returns false if the code is unknown or too old. */
    suspend fun join(code: String, name: String): Boolean

    suspend fun createInvite(): ListInvite

    suspend fun removeMember(id: String)

    /** The list goes on without the user, or is deleted if nobody else is on it. */
    suspend fun leave()

    /** Leaves the list and removes everything that is known about the user. Does nothing if there is nothing. */
    suspend fun forgetUser()

    /** If the product is on the list already, that item is opened again and gets the new [quantity], if any. */
    suspend fun addItem(name: String, quantity: String?)

    suspend fun updateItem(item: ShoppingItem)

    suspend fun removeItems(ids: List<String>)
}

class NoConnectionException(cause: Throwable?) : IOException("The server cannot be reached", cause)
