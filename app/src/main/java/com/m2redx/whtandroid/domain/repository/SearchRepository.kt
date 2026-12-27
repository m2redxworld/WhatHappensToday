package com.m2redx.whtandroid.domain.repository

import com.m2redx.whtandroid.domain.search.SearchSource
import kotlinx.coroutines.flow.Flow

interface SearchRepository {

    /** All that can be searched. */
    fun observeSource(): Flow<SearchSource>
}
