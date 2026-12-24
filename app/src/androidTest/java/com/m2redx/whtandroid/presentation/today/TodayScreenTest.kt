package com.m2redx.whtandroid.presentation.today

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.presentation.EventItem
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TodayScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 22)
    private val changes = mutableListOf<Pair<String, Boolean>>()

    @Test
    fun emptyDayShowsDateAndEmptyState() {
        show(TodayUiState(isLoading = false, date = today))

        compose.onNodeWithText("22 Aralık Salı").assertIsDisplayed()
        compose.onNodeWithText("Bugün için plan yok").assertIsDisplayed()
    }

    @Test
    fun connectedUserIsGreetedByFirstName() {
        show(TodayUiState(profile = Profile("Ada Yılmaz", "Ada", "ada@example.com", photoPath = null)))

        compose.onNodeWithText("Merhaba, Ada").assertIsDisplayed()
    }

    @Test
    fun onlyCompletableItemsHaveACheckbox() {
        show(
            TodayUiState(
                isLoading = false,
                date = today,
                items = listOf(item("toplantı", EventType.EVENT), item("görev", EventType.TASK)),
            ),
        )

        // Fails if the meeting has a checkbox too, because the match must be unique.
        compose.onNode(isToggleable()).assertIsOff().performClick()

        assertEquals(listOf("görev" to true), changes)
    }

    @Test
    fun nowMarkerSeparatesPastFromUpcoming() {
        show(
            TodayUiState(
                isLoading = false,
                date = today,
                now = LocalTime.of(12, 0),
                items = listOf(
                    item("geçmiş", EventType.TASK),
                    item("gelecek", EventType.TASK).copy(startTime = LocalTime.of(18, 0)),
                ),
            ),
        )

        val past = compose.onNodeWithText("geçmiş").getUnclippedBoundsInRoot()
        val now = compose.onNodeWithText("Şimdi").getUnclippedBoundsInRoot()
        val upcoming = compose.onNodeWithText("gelecek").getUnclippedBoundsInRoot()
        assertTrue(past.bottom <= now.top && now.bottom <= upcoming.top)
    }

    private fun show(state: TodayUiState) = compose.setContent {
        WhtTheme {
            TodayScreen(
                uiState = state,
                onCompletedChange = { item, isCompleted -> changes += item.event.id to isCompleted },
                onUpdateFailureShown = {},
                onEventClick = {},
                onSettingsClick = {},
                snackbarHostState = SnackbarHostState(),
            )
        }
    }

    private fun item(id: String, type: EventType) = EventItem(
        event = Event(
            id = id,
            title = id,
            description = null,
            type = type,
            startAt = 0,
            endAt = null,
            isAllDay = false,
            timezone = "Europe/Istanbul",
            recurrenceRule = null,
            reminderMinutesBefore = null,
            isCompleted = false,
            createdAt = 0,
            updatedAt = 0,
        ),
        scheduledDate = today,
        startTime = LocalTime.of(9, 0),
        endTime = null,
        isCompleted = false,
    )
}
