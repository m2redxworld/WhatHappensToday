package com.m2redx.whtandroid.presentation

import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import java.time.LocalDate
import kotlinx.coroutines.flow.filterNotNull

/** Pages are counted in days since 1970, so a page always means the same day. */
private val PageCount = LocalDate.of(2200, 1, 1).toEpochDay().toInt()

fun dateOfPage(page: Int): LocalDate = LocalDate.ofEpochDay(page.toLong())

private val LocalDate.page: Int get() = toEpochDay().coerceIn(0L, PageCount - 1L).toInt()

/**
 * A pager with one page for each day. It follows [selectedDate], and reports the day the user swipes to.
 * See [dateOfPage].
 */
@Composable
fun rememberDayPagerState(selectedDate: LocalDate, onDateChange: (LocalDate) -> Unit): PagerState {
    val pagerState = rememberPagerState(initialPage = selectedDate.page) { PageCount }
    val currentOnDateChange by rememberUpdatedState(onDateChange)
    // The last day both sides agreed on. Tells a swipe apart from a selection made elsewhere.
    var agreedPage by remember { mutableStateOf(selectedDate.page) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage.takeUnless { pagerState.isScrollInProgress } }
            .filterNotNull()
            .collect { page ->
                if (page != agreedPage) {
                    agreedPage = page
                    currentOnDateChange(dateOfPage(page))
                }
            }
    }
    LaunchedEffect(selectedDate) {
        val page = selectedDate.page
        if (page != agreedPage) {
            agreedPage = page
            pagerState.animateScrollToPage(page)
        }
    }
    return pagerState
}
