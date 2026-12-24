package com.m2redx.whtandroid.presentation.cycle

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.Period
import com.m2redx.whtandroid.domain.repository.CycleSettings
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CycleScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 24)
    private val changes = mutableListOf<Any?>()

    private fun show(isOn: Boolean, vararg periods: Period) = compose.setContent {
        WhtTheme {
            CycleScreen(
                uiState = CycleUiState(today, CycleSettings(isOn), periods.toList()),
                actions = CycleActions(
                    onSettingsChange = { changes += it },
                    onSave = { period, replaced -> changes += period to replaced },
                    onRemoveAll = { changes += "all" },
                ),
            )
        }
    }

    @Test
    fun startsOnlyWhenAskedTo() {
        show(isOn = false)
        compose.onNodeWithText("Bugün başladı").assertDoesNotExist()
        compose.onNodeWithText("Takibi aç").performClick()
        assertEquals(listOf<Any?>(CycleSettings(isOn = true)), changes)
    }

    @Test
    fun anOngoingPeriodCanBeEnded() {
        val period = Period(today.minusDays(3))
        show(isOn = true, period)
        compose.onNodeWithText("25 gün kaldı").assertIsDisplayed()
        compose.onNodeWithText("Bugün bitti").performClick()
        assertEquals(listOf<Any?>(period.copy(end = today) to period), changes)
    }

    @Test
    fun overlappingDaysAreRefusedAndDeletingAsksFirst() {
        show(isOn = true, Period(today.minusDays(3), today))
        compose.onNodeWithText("Bugün başladı").assertDoesNotExist()
        compose.onNodeWithText("Başka gün ekle").performClick()
        compose.onNodeWithText("Kaydet").assertIsNotEnabled()
        compose.onNodeWithText("Vazgeç").performClick()

        compose.onNodeWithText("Kayıtları sil").performScrollTo().performClick()
        assertEquals(emptyList<Any?>(), changes)
        compose.onNodeWithText("Sil").performClick()
        assertEquals(listOf<Any?>("all"), changes)
    }
}
