package com.m2redx.whtandroid.presentation.navigation

import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.espresso.Espresso.pressBack
import androidx.test.platform.app.InstrumentationRegistry
import com.m2redx.whtandroid.MainActivity
import com.m2redx.whtandroid.core.time.toDayText
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Runs against the real activity and Hilt graph. */
class NavigationTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    // Nothing is drawn until the saved theme has been read from disk.
    @Before
    fun waitForFirstScreen() {
        // Otherwise the system's permission dialog covers the voice screen.
        InstrumentationRegistry.getInstrumentation().run {
            uiAutomation.grantRuntimePermission(targetContext.packageName, Manifest.permission.RECORD_AUDIO)
        }
        waitFor("Bugün")
    }

    @Test
    fun tabsOpenAndBackReturnsToToday() {
        tab("Bugün").assertIsSelected()

        tab("Takvim").performClick().assertIsSelected()
        pressBack()

        tab("Bugün").assertIsSelected()
        compose.onNodeWithText("What Happens Today?").assertIsDisplayed()
    }

    @Test
    fun captureOpensOverTheTabsAndReturnsToTheSameTab() {
        tab("Takvim").performClick()

        compose.onNodeWithContentDescription("Sesle ekle").performClick()
        compose.onNodeWithContentDescription("Onayla").assertIsNotEnabled()
        tab("Takvim").assertDoesNotExist()

        compose.onNodeWithContentDescription("Vazgeç").performClick()
        tab("Takvim").assertIsSelected()
    }

    @Test
    fun calendarOpensOtherMonthsAndKeepsThePickedDay() {
        val firstOfNextMonth = YearMonth.now().plusMonths(1).atDay(1).toDayText()
        tab("Takvim").performClick()
        waitForText(LocalDate.now().toDayText())

        compose.onNodeWithContentDescription("Sonraki ay").performClick()
        waitForText(firstOfNextMonth)

        tab("Bugün").performClick()
        tab("Takvim").performClick()
        waitForText(firstOfNextMonth)

        compose.onNodeWithContentDescription("Önceki ay").performClick()
        waitForText(LocalDate.now().toDayText())
        compose.onNode(hasContentDescription("Bugün, ", substring = true) and isSelectable()).assertIsSelected()
    }

    @Test
    fun selectedTabSurvivesActivityRecreation() {
        tab("Takvim").performClick()

        compose.activityRule.scenario.recreate()

        waitFor("Takvim")
        tab("Takvim").assertIsSelected()
    }

    @Test
    fun themeChoiceIsAppliedAndRemembered() {
        compose.onNodeWithContentDescription("Ayarlar").performClick()
        try {
            chooseTheme("Koyu")
            compose.activityRule.scenario.recreate()
            waitForTheme("Koyu")
        } finally {
            chooseTheme("Sistem")
        }

        compose.onNodeWithContentDescription("Geri").performClick()
        tab("Bugün").assertIsSelected()
    }

    @Test
    fun capturedTextBecomesAnEventThatCanBeEditedAndDeleted() {
        val title = "Deneme ${System.nanoTime()}"
        compose.onNodeWithContentDescription("Sesle ekle").performClick()
        compose.onNodeWithContentDescription("Aklındakini söyle ya da yaz").performTextReplacement(title)
        compose.onNodeWithContentDescription("Onayla").performClick()
        compose.onNodeWithText("Kaydet").performClick()

        openEvent(title)
        compose.onNodeWithText(title).performTextReplacement("$title yeni")
        compose.onNodeWithText("Kaydet").performClick()

        openEvent("$title yeni")
        compose.onNodeWithContentDescription("Sil").performClick()
        compose.onNodeWithText("Sil").performClick()

        waitFor("Bugün")
        compose.waitUntil(TIMEOUT_MILLIS) {
            compose.onAllNodes(hasText("$title yeni")).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun openEvent(title: String) {
        waitFor("Bugün")
        compose.waitUntil(TIMEOUT_MILLIS) {
            runCatching { compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(title)) }.isSuccess
        }
        compose.onNodeWithText(title).performClick()
        compose.waitUntil(TIMEOUT_MILLIS) {
            compose.onAllNodes(hasText("Kaydı düzenle")).fetchSemanticsNodes().isNotEmpty() &&
                compose.onAllNodes(hasSetTextAction() and hasText(title)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun chooseTheme(label: String) {
        compose.onNode(hasText(label) and isSelectable()).performClick()
        waitForTheme(label)
    }

    private fun waitForTheme(label: String) = compose.waitUntil(TIMEOUT_MILLIS) {
        compose.onAllNodes(hasText(label) and isSelectable() and isSelected())
            .fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitForText(text: String) = compose.waitUntil(TIMEOUT_MILLIS) {
        compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitFor(tab: String) = compose.waitUntil(TIMEOUT_MILLIS) {
        compose.onAllNodes(hasContentDescription(tab) and isSelectable()).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tab(label: String) = compose.onNode(hasContentDescription(label) and isSelectable())

    private companion object {
        const val TIMEOUT_MILLIS = 15_000L
    }
}
