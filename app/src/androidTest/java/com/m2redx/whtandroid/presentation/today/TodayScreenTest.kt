package com.m2redx.whtandroid.presentation.today

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.Event
import com.m2redx.whtandroid.domain.model.EventType
import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.EventMenuActions
import com.m2redx.whtandroid.presentation.LoadedDays
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TodayScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 22)
    private val shownDays = mutableListOf<LocalDate>()
    private val moves = mutableListOf<Pair<String, LocalDate>>()
    private val changes = mutableListOf<Pair<String, Boolean>>()

    @Test
    fun emptyDayShowsDateAndEmptyState() {
        show(emptyList())

        compose.onNodeWithText("22 Aralık Salı").assertIsDisplayed()
        compose.onNodeWithText("Bomboş").assertIsDisplayed()
        compose.onNodeWithText("Plan ekle").assertIsDisplayed()
    }

    @Test
    fun connectedUserIsGreetedByFirstName() {
        show(emptyList(), Profile("Ada Yılmaz", "Ada", "ada@example.com", photoPath = null))

        compose.onNodeWithText("Merhaba, Ada").assertIsDisplayed()
    }

    @Test
    fun onlyCompletableItemsHaveACheckbox() {
        show(
            listOf(item("toplantı", EventType.EVENT), item("görev", EventType.TASK)),
        )

        // Fails if the meeting has a checkbox too, because the match must be unique.
        compose.onNode(isToggleable()).assertIsOff().performClick()

        assertEquals(listOf("görev" to true), changes)
    }

    @Test
    fun whatIsLeftOfTheDayComesInTheOrderItMatters() {
        show(
            listOf(
                item("biten", EventType.TASK).copy(isCompleted = true),
                item("kaçan", EventType.TASK),
                item("gelecek", EventType.TASK).copy(startTime = LocalTime.of(18, 0)),
            ),
        )

        compose.onNodeWithText("6 saat").assertExists()
        compose.onNodeWithText("sonra gelecek").assertExists()
        val done = compose.onNodeWithText("1 plan bitti").getUnclippedBoundsInRoot()
        val missed = compose.onNode(hasText("kaçan") and hasClickAction()).getUnclippedBoundsInRoot()
        val upcoming = compose.onNode(hasText("gelecek") and hasClickAction()).getUnclippedBoundsInRoot()
        assertTrue(done.bottom <= missed.top && missed.bottom <= upcoming.top)

        // What is done is out of the way until somebody asks for it.
        compose.onAllNodesWithText("biten").assertCountEquals(0)
        compose.onNodeWithText("1 plan bitti").performClick()
        compose.onNodeWithText("biten").assertIsDisplayed()
    }

    @Test
    fun aMissedPlanCanBeTakenAlongToTomorrow() {
        show(listOf(item("kaçan", EventType.TASK)))

        compose.onNode(hasContentDescription("kaçan, yarına al")).performClick()

        assertEquals(listOf("kaçan" to today.plusDays(1)), moves)
    }

    @Test
    fun screenReadersHearTheTimeTogetherWithTheTitle() {
        show(
            listOf(
                item("geçmiş", EventType.TASK),
                item("gelecek", EventType.TASK).copy(startTime = LocalTime.of(18, 0)),
            ),
        )

        compose.onNode(hasText("gelecek") and hasClickAction() and hasContentDescription("18:00")).assertIsDisplayed()
        // The time is not a stop of its own.
        compose.onAllNodesWithText("18:00").assertCountEquals(0)
    }

    @Test
    fun swipingLeftOpensTheNextDayAndTheButtonReturns() {
        show(emptyList())

        compose.onRoot().performTouchInput { swipeLeft() }
        compose.onNodeWithText("Yarın").assertIsDisplayed()
        compose.onNodeWithText("23 Aralık Çarşamba").assertIsDisplayed()

        compose.onRoot().performTouchInput { swipeRight() }
        compose.onRoot().performTouchInput { swipeRight() }
        compose.onNodeWithText("Dün").assertIsDisplayed()

        compose.onNode(hasText("Bugüne dön") and isPlaced).performClick()
        compose.onNodeWithText("Bomboş").assertIsDisplayed()
        assertEquals(listOf(1L, 0L, -1L, 0L), shownDays.map { ChronoUnit.DAYS.between(today, it) })
    }

    /** Leaves out the next page, which is prepared before it comes into view. */
    private val isPlaced = SemanticsMatcher("is placed") { it.layoutInfo.isPlaced }

    private fun show(items: List<EventItem>, profile: Profile? = null) = compose.setContent {
        var selectedDate by remember { mutableStateOf(today) }
        WhtTheme {
            TodayScreen(
                uiState = TodayUiState(
                    today = today,
                    now = LocalTime.of(12, 0),
                    selectedDate = selectedDate,
                    days = LoadedDays(today.minusDays(3), today.plusDays(3), mapOf(today to items)),
                    profile = profile,
                ),
                onDateChange = {
                    shownDays += it
                    selectedDate = it
                },
                onCompletedChange = { item, isCompleted -> changes += item.event.id to isCompleted },
                onUpdateFailureShown = {},
                onEventClick = {},
                menuActions = EventMenuActions(onMove = { items, date -> items.forEach { moves += it.event.id to date } }),
                links = TodayLinks(),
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
