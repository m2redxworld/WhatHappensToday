package com.m2redx.whtandroid.presentation.settings

import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.ReminderSettings
import com.m2redx.whtandroid.domain.model.ThemePreference
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val changes = mutableListOf<ReminderSettings>()

    @Test
    fun unfinishedFeaturesAreLabelledAndCannotBePressed() {
        show(canNotify = true)

        compose.onNode(hasText("Google ile bağlan") and hasText("Yakında"))
            .performScrollTo()
            .assertIsDisplayed()
            .assertHasNoClickAction()
    }

    @Test
    fun remindersCanBeTurnedOffAndGetAnotherDefault() {
        show(canNotify = true)

        compose.onNode(isToggleable()).assertIsOn().performClick()
        compose.onNodeWithText("Varsayılan hatırlatma").performScrollTo().performClick()
        compose.onNodeWithText("1 saat önce").performClick()

        assertEquals(
            listOf(ReminderSettings(isEnabled = false), ReminderSettings(defaultMinutesBefore = 60)),
            changes,
        )
    }

    @Test
    fun blockedNotificationsAreShownAsOff() {
        show(canNotify = false)

        compose.onNode(isToggleable()).assertIsOff()
        compose.onNodeWithText("Bildirimlere izin ver").performScrollTo().assertIsDisplayed()
    }

    private fun show(canNotify: Boolean) = compose.setContent {
        WhtTheme {
            SettingsScreen(
                uiState = SettingsUiState(ThemePreference.SYSTEM, ReminderSettings()),
                canNotify = canNotify,
                onThemeChange = {},
                onRemindersChange = { changes += it },
                onOpenNotificationSettings = {},
                onBack = {},
            )
        }
    }
}
