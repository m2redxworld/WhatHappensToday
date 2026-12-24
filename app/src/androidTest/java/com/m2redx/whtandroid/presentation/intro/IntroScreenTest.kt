package com.m2redx.whtandroid.presentation.intro

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class IntroScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private var done = 0

    @Test
    fun leadsThroughAllPages() {
        compose.setContent { WhtTheme { IntroScreen(onDone = { done++ }) } }
        compose.onNodeWithText("Günün tek yolda").assertIsDisplayed()
        repeat(3) { compose.onNodeWithText("Devam").performClick() }
        compose.onNodeWithText("Zamanı gelince çalar").assertIsDisplayed()
        compose.onNodeWithText("Atla").assertDoesNotExist()
        assertEquals(0, done)

        compose.onNodeWithText("Başla").performClick()
        compose.runOnIdle { assertEquals(1, done) }
    }

    @Test
    fun canBeSkipped() {
        compose.setContent { WhtTheme { IntroScreen(onDone = { done++ }) } }
        compose.onNodeWithText("Atla").performClick()
        compose.runOnIdle { assertEquals(1, done) }
    }
}
