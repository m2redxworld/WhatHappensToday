package com.m2redx.whtandroid.presentation.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.CalendarSettings
import com.m2redx.whtandroid.domain.model.DeviceCalendar
import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.domain.model.ReminderSettings
import com.m2redx.whtandroid.domain.model.ThemePreference
import com.m2redx.whtandroid.presentation.account.ConnectionState
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val changes = mutableListOf<ReminderSettings>()
    private val accountClicks = mutableListOf<String>()
    private val calendarChanges = mutableListOf<CalendarSettings>()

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

        compose.onNode(isToggleable() and hasText("Hatırlatma bildirimleri")).assertIsOn().performClick()
        compose.onNodeWithText("Varsayılan hatırlatma").performScrollTo().performClick()
        compose.onNodeWithText("1 saat önce").performClick()

        assertEquals(
            listOf(ReminderSettings(isEnabled = false), ReminderSettings(defaultMinutesBefore = 60)),
            changes,
        )
    }

    @Test
    fun remindersCanStopRinging() {
        show(canNotify = true)

        compose.onNode(isToggleable() and hasText("Alarm gibi çal")).performScrollTo().assertIsOn().performClick()

        assertEquals(listOf(ReminderSettings(isAlarm = false)), changes)
    }

    @Test
    fun blockedNotificationsAreShownAsOff() {
        show(canNotify = false)

        compose.onNode(isToggleable() and hasText("Hatırlatma bildirimleri")).assertIsOff()
        compose.onNodeWithText("Bildirimlere izin ver").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun calendarsCanBeLeftOut() {
        val own = DeviceCalendar(1, "İş", "a@example.com", isOwn = true)
        val holidays = DeviceCalendar(2, "Tatiller", "a@example.com", isOwn = false)
        show(
            canNotify = true,
            SettingsUiState(
                calendar = CalendarSettings(isEnabled = true),
                calendars = listOf(own, holidays),
            ),
            CalendarAccess.GRANTED,
        )

        compose.onNodeWithText("1 seçili").performScrollTo().performClick()
        compose.onNode(isToggleable() and hasText("Tatiller")).assertIsOff()
        compose.onNode(isToggleable() and hasText("İş")).assertIsOn().performClick()

        assertEquals(listOf(CalendarSettings(isEnabled = true, selectedIds = emptySet())), calendarChanges)
    }

    @Test
    fun calendarSaysThatMeetingsMayTakeAWhile() {
        val note = "toplantıların gelmesi birkaç dakika sürebilir"
        var uiState by mutableStateOf(SettingsUiState(calendar = CalendarSettings(isEnabled = false)))
        show(canNotify = true, { uiState }, CalendarAccess.GRANTED)
        compose.onNodeWithText(note, substring = true).assertDoesNotExist()

        uiState = SettingsUiState(calendar = CalendarSettings(isEnabled = true))

        compose.onNodeWithText(note, substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun failedConnectionIsExplainedAndCanBeRetried() {
        show(canNotify = true, SettingsUiState(account = AccountUiState(connection = ConnectionState(canConnect = true, error = R.string.settings_google_failed))))

        compose.onNodeWithText("Google hesabına bağlanılamadı. Biraz sonra yeniden dene.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Google ile bağlan").performScrollTo().performClick()

        assertEquals(listOf("connect"), accountClicks)
    }

    @Test
    fun connectedAccountIsShownAndCanBeDisconnected() {
        val profile = Profile("Ada Yılmaz", "Ada", "ada@example.com", photoPath = null)
        show(canNotify = true, SettingsUiState(account = AccountUiState(profile, ConnectionState(canConnect = true))))

        compose.onNode(hasText("Ada Yılmaz") and hasText("ada@example.com")).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Google hesabından çık").performScrollTo().performClick()

        assertEquals(listOf("disconnect"), accountClicks)
    }

    @Test
    fun theMorningSummaryIsOffUntilItIsTurnedOn() {
        var uiState by mutableStateOf(SettingsUiState(ThemePreference.SYSTEM, ReminderSettings()))
        show(canNotify = true, uiState = { uiState }, calendarAccess = CalendarAccess.NOT_GRANTED)

        compose.onNodeWithText("Özetin saati").assertDoesNotExist()
        compose.onNode(hasText("Sabah özeti") and isToggleable()).performScrollTo().assertIsOff().performClick()
        assertEquals(ReminderSettings(summaryAt = LocalTime.of(8, 0)), changes.last())

        uiState = SettingsUiState(ThemePreference.SYSTEM, changes.last())
        compose.onNode(hasText("Özetin saati") and hasText("08:00")).performScrollTo().assertIsDisplayed()
        compose.onNode(hasText("Sabah özeti") and isToggleable()).performClick()
        assertEquals(ReminderSettings(), changes.last())
    }

    private fun show(
        canNotify: Boolean,
        uiState: SettingsUiState = SettingsUiState(ThemePreference.SYSTEM, ReminderSettings()),
        calendarAccess: CalendarAccess = CalendarAccess.NOT_GRANTED,
    ) = show(canNotify, { uiState }, calendarAccess)

    private fun show(
        canNotify: Boolean,
        uiState: () -> SettingsUiState,
        calendarAccess: CalendarAccess,
    ) = compose.setContent {
        WhtTheme {
            SettingsScreen(
                uiState = uiState(),
                canNotify = canNotify,
                onThemeChange = {},
                onRemindersChange = { changes += it },
                onOpenNotificationSettings = {},
                isAlarmMuted = false,
                onTryAlarm = {},
                calendarAccess = calendarAccess,
                onCalendarChange = { calendarChanges += it },
                onOpenAppSettings = {},
                onConnectGoogle = { accountClicks += "connect" },
                onDisconnectGoogle = { accountClicks += "disconnect" },
                onBack = {},
                onIntroClick = {},
            )
        }
    }
}
