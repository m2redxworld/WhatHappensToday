package com.m2redx.whtandroid.presentation.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.repository.BackupSummary
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BackupSectionTest {

    @get:Rule
    val compose = createComposeRule()

    private val clicks = mutableListOf<String>()

    @Test
    fun saysWhatIsReplacedBeforeRestoring() {
        val made = LocalDateTime.of(2026, 12, 25, 9, 5).atZone(ZoneId.systemDefault()).toInstant()
        show(BackupUiState(found = FoundBackup("a", BackupSummary(made, 23, 73, 0, 2, 0, 0))))

        compose.onNodeWithText("09:05 tarihli yedek: 23 plan, 73 spor seti, 2 kilo kaydı.", substring = true)
            .assertIsDisplayed()
        compose.onNodeWithText("Şu anki kayıtların silinir", substring = true).assertIsDisplayed()
        compose.onNode(hasText("Vazgeç")).performClick()
        compose.onNode(hasText("Geri yükle") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(listOf("dismiss", "restore"), clicks)
    }

    @Test
    fun waitsWhileWorking() {
        show(BackupUiState(isWorking = true))

        compose.onNodeWithText("Yedek al").assertIsNotEnabled()
        compose.onNodeWithText("Geri yükle").assertIsNotEnabled()
    }

    @Test
    fun showsHowItWent() {
        show(BackupUiState(message = R.string.backup_saved))

        compose.onNodeWithText("Yedek kaydedildi.").assertIsDisplayed()
        compose.onNodeWithText("Yedek al").performClick()
        compose.onNodeWithText("Geri yükle").performClick()
        assertEquals(listOf("save", "open"), clicks)
    }

    private fun show(uiState: BackupUiState) = compose.setContent {
        WhtTheme {
            BackupSection(
                uiState = uiState,
                onSaveClick = { clicks += "save" },
                onOpenClick = { clicks += "open" },
                onRestore = { clicks += "restore" },
                onDismiss = { clicks += "dismiss" },
            )
        }
    }
}
