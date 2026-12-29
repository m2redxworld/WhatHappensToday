package com.m2redx.whtandroid.presentation.profile

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.Gender
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ProfileScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val saved = mutableListOf<BodyInfo>()

    @Test
    fun unknownBodyInfoKeepsItsLines() {
        show(BodyInfo())

        listOf("Cinsiyet", "Doğum tarihi", "Boy", "Kilo").forEach {
            compose.onNode(hasText(it) and hasText("Ekle")).assertIsDisplayed()
        }
        compose.onAllNodesWithText("Düzenle").assertCountEquals(0)
    }

    @Test
    fun aMissingLineCanBeFilledInLater() {
        show(BodyInfo(Gender.MALE, birthDate = null, heightCm = 180, weightKg = 80.0))

        compose.onAllNodesWithText("Ekle").assertCountEquals(1)
        compose.onNode(hasText("Doğum tarihi") and hasText("Ekle")).performClick()
        compose.onNodeWithContentDescription("Doğum tarihi").performClick()
        compose.onNodeWithText("15 Ocak 2000", substring = true).performClick()
        compose.onNodeWithText("Tamam").performClick()
        compose.onNodeWithText("Kaydet").performClick()

        assertEquals(listOf(BodyInfo(Gender.MALE, LocalDate.of(2000, 1, 15), 180, 80.0)), saved)
    }

    @Test
    fun theBirthDateCanBeTakenBack() {
        show(BodyInfo(birthDate = LocalDate.of(1990, 2, 5), heightCm = 180))

        compose.onNodeWithText("Düzenle").performClick()
        compose.onNodeWithContentDescription("Doğum tarihini sil").performClick()
        compose.onNodeWithText("Kaydet").performClick()

        assertEquals(listOf(BodyInfo(heightCm = 180)), saved)
    }

    private fun show(body: BodyInfo) = compose.setContent {
        WhtTheme { ProfileScreen(ProfileUiState(profile = null, body = body), ProfileActions(onBodyChange = { saved += it })) }
    }
}
