package com.m2redx.whtandroid.domain.model

/** @property quantity as the user wrote it, such as "2 litre". */
data class ShoppingItem(
    val id: String,
    val name: String,
    val quantity: String?,
    val isChecked: Boolean,
)

data class ListProgress(val checked: Int, val total: Int)
