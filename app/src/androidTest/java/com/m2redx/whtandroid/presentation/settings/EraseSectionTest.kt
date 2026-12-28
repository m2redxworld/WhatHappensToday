package com.m2redx.whtandroid.presentation.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EraseSectionTest {

    @get:Rule
    val compose = createComposeRule()

    private var erased = 0

    @Test
    fun nothingIsErasedUntilTheUserAgrees() {
        show(EraseUiState())

        compose.onNodeWithText("Tüm verilerimi sil").performClick()
        compose.onNodeWithText("Bu geri alınamaz.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Vazgeç").performClick()
        compose.onNodeWithText("Hepsini sil").assertDoesNotExist()
        assertEquals(0, erased)

        compose.onNodeWithText("Tüm verilerimi sil").performClick()
        compose.onNodeWithText("Hepsini sil").performClick()
        compose.onNodeWithText("Hepsini sil").assertDoesNotExist()
        assertEquals(1, erased)
    }

    @Test
    fun waitsWhileWorking() {
        show(EraseUiState(isWorking = true))

        compose.onNodeWithText("Tüm verilerimi sil").assertIsNotEnabled()
    }

    @Test
    fun saysWhenItFailed() {
        show(EraseUiState(hasFailed = true))

        compose.onNodeWithText("Verilerinin hepsi silinemedi. Yeniden dene.").assertIsDisplayed()
    }

    private fun show(uiState: EraseUiState) = compose.setContent {
        WhtTheme { EraseSection(uiState = uiState, onErase = { erased++ }) }
    }
}
