package com.m2redx.whtandroid.presentation.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollTo
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.ThemePreference
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun unfinishedFeaturesAreLabelledAndCannotBePressed() {
        compose.setContent {
            WhtTheme { SettingsScreen(SettingsUiState(ThemePreference.SYSTEM), onThemeChange = {}, onBack = {}) }
        }

        listOf("Hatırlatma bildirimleri", "Varsayılan hatırlatma", "Google ile bağlan").forEach { feature ->
            compose.onNode(hasText(feature) and hasText("Yakında"))
                .performScrollTo()
                .assertIsDisplayed()
                .assertHasNoClickAction()
        }
    }
}
