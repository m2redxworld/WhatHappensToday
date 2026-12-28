package com.m2redx.whtandroid.presentation.welcome

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.presentation.account.ConnectionState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class StartScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val clicks = mutableListOf<String>()

    @Test
    fun offersBothWaysAndSaysWhatWentWrong() {
        show(ConnectionState(canConnect = true, error = R.string.settings_google_failed))

        compose.onNodeWithText("Google hesabına bağlanılamadı.", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Google hesabınla bağlan").performScrollTo().performClick()
        compose.onNodeWithText("Misafir olarak devam et").performScrollTo().performClick()

        assertEquals(listOf("connect", "guest"), clicks)
    }

    @Test
    fun waitsWhileConnecting() {
        show(ConnectionState(canConnect = true, isConnecting = true))

        compose.onNodeWithContentDescription("Bağlanıyor", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Misafir olarak devam et").assertIsNotEnabled()
    }

    private fun show(connection: ConnectionState) = compose.setContent {
        WhtTheme { StartScreen(connection, onConnect = { clicks += "connect" }, onGuest = { clicks += "guest" }) }
    }
}
