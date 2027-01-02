package com.m2redx.whtandroid.presentation.profile

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.Activity
import com.m2redx.whtandroid.domain.model.Allergen
import com.m2redx.whtandroid.domain.model.BodyGoal
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.DailyNeed
import com.m2redx.whtandroid.domain.model.EatingHabits
import com.m2redx.whtandroid.domain.model.Gender
import com.m2redx.whtandroid.domain.model.HealthInfo
import com.m2redx.whtandroid.domain.model.NutritionGoal
import com.m2redx.whtandroid.domain.model.PersonalDetails
import com.m2redx.whtandroid.domain.model.WeightAim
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

        listOf("Cinsiyet", "Boy", "Kilo").forEach {
            compose.onAllNodes(hasText(it) and hasText("Ekle")).assertCountEquals(0)
        }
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

    @Test
    fun aGoalIsAnsweredAndItsEstimateTakenOver() {
        val changes = mutableListOf<PersonalDetails>()
        val goals = mutableListOf<NutritionGoal>()
        val estimate = NutritionGoal(2_300, 115)
        val state = ProfileUiState(profile = null, need = DailyNeed.Known(2_800, estimate, WeightAim.LOSE))
        compose.setContent {
            WhtTheme {
                ProfileScreen(state, ProfileActions(onDetailsChange = { changes += it }, onUseGoal = { goals += it }))
            }
        }

        compose.onNodeWithText("Yemek hedefim yap").performScrollTo().performClick()
        assertEquals(listOf(estimate), goals)

        compose.onNode(hasText("Kilo hedefi") and hasText("Ekle")).performScrollTo().performClick()
        compose.onNodeWithText("Hareketli").performClick()
        compose.onNodeWithText("Kilo ver").performClick()
        compose.onNodeWithText("Hedef kilo (kg)").performTextInput("5")
        compose.onNodeWithText("Kaydet").assertIsNotEnabled()
        compose.onNodeWithText("Hedef kilo (kg)").performTextReplacement("82,5")
        compose.onNodeWithText("Kaydet").performClick()
        assertEquals(listOf(PersonalDetails(BodyGoal(Activity.MEDIUM, WeightAim.LOSE, 82.5))), changes)
    }

    @Test
    fun theEmergencyCardRepeatsWhatIsKnown() {
        val called = mutableListOf<String>()
        val state = ProfileUiState(
            profile = null,
            body = BodyInfo(birthDate = LocalDate.of(1990, 2, 5)),
            details = PersonalDetails(
                eating = EatingHabits(allergens = setOf(Allergen.PEANUT)),
                health = HealthInfo(allergies = "Penisilin", contactName = "Ada", contactPhone = "0500"),
            ),
        )
        compose.setContent {
            WhtTheme { EmergencyCardScreen(state, LocalDate.of(2026, 12, 24), onDial = { called += it }, onBack = {}) }
        }

        compose.onNode(hasText("Kan grubu") and hasText("Girilmedi")).assertIsDisplayed()
        compose.onNodeWithText("36 (05.02.1990)").assertIsDisplayed()
        compose.onNodeWithText("Penisilin, Yer fıstığı").assertIsDisplayed()
        compose.onNodeWithText("Ara: Ada").performScrollTo().performClick()
        compose.onNodeWithText("Ara: 112").performScrollTo().performClick()
        assertEquals(listOf("0500", "112"), called)
    }

    private fun show(body: BodyInfo) = compose.setContent {
        WhtTheme { ProfileScreen(ProfileUiState(profile = null, body = body), ProfileActions(onBodyChange = { saved += it })) }
    }
}
