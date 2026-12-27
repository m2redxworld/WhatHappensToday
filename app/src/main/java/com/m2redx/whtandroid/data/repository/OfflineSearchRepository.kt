package com.m2redx.whtandroid.data.repository

import com.m2redx.whtandroid.data.local.ONE_OFF_DAY
import com.m2redx.whtandroid.data.local.SearchDao
import com.m2redx.whtandroid.data.local.toDomain
import com.m2redx.whtandroid.domain.model.EventDay
import com.m2redx.whtandroid.domain.repository.SearchRepository
import com.m2redx.whtandroid.domain.search.SearchSource
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

class OfflineSearchRepository @Inject constructor(private val dao: SearchDao) : SearchRepository {

    override fun observeSource(): Flow<SearchSource> =
        combine(dao.observeEvents(), dao.observeContents()) { events, contents ->
            SearchSource(
                events = events.map { it.toDomain() },
                contents = contents.groupBy(
                    keySelector = { row ->
                        EventDay(row.eventId, row.epochDay.takeIf { it != ONE_OFF_DAY }?.let(LocalDate::ofEpochDay))
                    },
                    valueTransform = { it.name },
                ),
            )
        }.flowOn(Dispatchers.Default)
}
