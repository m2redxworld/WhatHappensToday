package com.m2redx.whtandroid.presentation.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.pressBack
import com.m2redx.whtandroid.MainActivity
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Runs against the real activity and Hilt graph. */
class NavigationTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    // Nothing is drawn until the saved theme has been read from disk.
    @Before
    fun waitForFirstScreen() = waitFor("Bugün")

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
        compose.onNodeWithText("Yeni kayıt").assertIsDisplayed()
        tab("Takvim").assertDoesNotExist()

        compose.onNodeWithContentDescription("Kapat").performClick()
        tab("Takvim").assertIsSelected()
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

    private fun chooseTheme(label: String) {
        compose.onNode(hasText(label) and isSelectable()).performClick()
        waitForTheme(label)
    }

    private fun waitForTheme(label: String) = compose.waitUntil(TIMEOUT_MILLIS) {
        compose.onAllNodes(hasText(label) and isSelectable() and isSelected())
            .fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitFor(tab: String) = compose.waitUntil(TIMEOUT_MILLIS) {
        compose.onAllNodes(hasContentDescription(tab) and isSelectable()).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tab(label: String) = compose.onNode(hasContentDescription(label) and isSelectable())

    private companion object {
        const val TIMEOUT_MILLIS = 15_000L
    }
}
