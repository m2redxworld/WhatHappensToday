package com.m2redx.whtandroid.presentation.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.pressBack
import com.m2redx.whtandroid.MainActivity
import org.junit.Rule
import org.junit.Test

/** Runs against the real activity and Hilt graph. */
class NavigationTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun everyTabOpensAndBackReturnsToToday() {
        tab("Bugün").assertIsSelected()

        tab("Takvim").performClick().assertIsSelected()
        tab("Ayarlar").performClick().assertIsSelected()
        compose.onNodeWithContentDescription("Sesle ekle").assertDoesNotExist()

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

        tab("Takvim").assertIsSelected()
    }

    private fun tab(label: String) = compose.onNode(hasText(label) and isSelectable())
}
