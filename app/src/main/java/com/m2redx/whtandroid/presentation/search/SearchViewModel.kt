package com.m2redx.whtandroid.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.core.time.CurrentTime
import com.m2redx.whtandroid.domain.repository.SearchRepository
import com.m2redx.whtandroid.domain.search.SearchResults
import com.m2redx.whtandroid.domain.search.search
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** @property query what [results] were found with; blank before anything is searched. */
data class SearchUiState(val query: String, val today: LocalDate, val results: SearchResults)

@HiltViewModel
class SearchViewModel @Inject constructor(searchRepository: SearchRepository, currentTime: CurrentTime) : ViewModel() {

    private val query = MutableStateFlow("")

    /** Null until everything has been loaded. */
    val uiState: StateFlow<SearchUiState?> = combine(
        searchRepository.observeSource(),
        query,
        currentTime.minutes.map { it.toLocalDate() }.distinctUntilChanged(),
    ) { source, query, today -> SearchUiState(query, today, source.search(query, today)) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun search(query: String) {
        this.query.value = query.trim()
    }
}
