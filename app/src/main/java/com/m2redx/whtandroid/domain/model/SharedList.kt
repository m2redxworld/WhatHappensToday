package com.m2redx.whtandroid.domain.model

import java.time.Instant

/** A shopping list that several people keep together. */
sealed interface SharedListState {

    /** @property wasRemoved someone took the user off the list. */
    data class None(val wasRemoved: Boolean = false) : SharedListState

    /**
     * @property items open ones first; otherwise in the order they were added.
     * @property members in the order they joined.
     */
    data class Joined(val items: List<ShoppingItem>, val members: List<ListMember>) : SharedListState {
        val isOwner: Boolean get() = members.any { it.isMe && it.isOwner }
    }
}

/** @property isOwner whether this one may take others off the list. */
data class ListMember(val id: String, val name: String, val isMe: Boolean, val isOwner: Boolean)

/** Lets others join a list until [expiresAt]. */
data class ListInvite(val code: String, val expiresAt: Instant)
