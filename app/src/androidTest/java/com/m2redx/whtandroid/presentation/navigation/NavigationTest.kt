package com.m2redx.whtandroid.presentation.navigation

import android.Manifest
import android.os.Build
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.espresso.Espresso
import androidx.test.espresso.Espresso.pressBack
import androidx.test.platform.app.InstrumentationRegistry
import com.m2redx.whtandroid.MainActivity
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toFullDateText
import com.m2redx.whtandroid.presentation.widget.WidgetEntryPoint
import com.m2redx.whtandroid.presentation.widget.WidgetLink
import dagger.hilt.android.EntryPointAccessors
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Runs against the real activity and Hilt graph. */
class NavigationTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    // Nothing is drawn until the saved theme has been read from disk.
    @Before
    fun waitForFirstScreen() {
        allowNotifications()
        // Otherwise the system's permission dialog covers the voice screen.
        InstrumentationRegistry.getInstrumentation().run {
            uiAutomation.grantRuntimePermission(targetContext.packageName, Manifest.permission.RECORD_AUDIO)
        }
        // The first test of a new installation is shown around and asked who it is.
        val today = hasContentDescription("Bugün")
        val questions = hasText("Şimdi değil")
        // Builds without a Google client ID have nothing to choose between.
        listOf(hasText("Atla"), hasText("Misafir olarak devam et"), questions).forEach { step ->
            compose.waitUntil(TIMEOUT_MILLIS) {
                compose.onAllNodes(step or questions or today).fetchSemanticsNodes().isNotEmpty()
            }
            if (compose.onAllNodes(step).fetchSemanticsNodes().isNotEmpty()) press(step)
        }
        waitFor("Bugün")
    }

    @Test
    fun bodyInfoGivesTheBasalMetabolismAndCanBeChanged() {
        fun edit(weight: String) {
            compose.onNode(hasSetTextAction() and hasText("Boy (cm)")).performTextReplacement("180")
            compose.onNode(hasSetTextAction() and hasText("Kilo (kg)")).performTextReplacement(weight)
            press(hasText("Kaydet"))
        }
        compose.onNode(hasContentDescription("Profil") and hasClickAction()).performClick()
        waitForText("Vücut bilgileri")
        press(hasText("Doğum tarihi"))
        press(hasText("Erkek"))
        press(hasContentDescription("Doğum tarihi"))
        press(hasText("Ocak 2000"))
        press(hasText("1998", substring = true))
        press(hasText("24 Ocak 1998", substring = true))
        press(hasText("Tamam"))
        edit("80,5")
        waitForText("80,5 kg")
        waitForText("24.01.1998")

        press(hasText("Düzenle"))
        edit("75")
        waitForText("75 kg")
        pressBack()
        tab("Spor").performClick()
        scrollTo(hasText("kcal / gün", substring = true))
    }

    @Test
    fun theWeekOpensFromToday() {
        openLink("Haftalık özet")
        waitForText("Tamamlanan planlar")
        compose.onNodeWithContentDescription("Sonraki hafta").assertIsNotEnabled()
        press(hasContentDescription("Önceki hafta"))
        compose.waitUntil(TIMEOUT_MILLIS) {
            compose.onAllNodes(hasContentDescription("Sonraki hafta") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        pressBack()
        waitFor("Bugün")
    }

    @Test
    fun aSuggestionIsOnlyPlannedOnceItIsAdded() {
        val name = "Vitamin${System.nanoTime()}"
        openLink("Öneriler")
        waitForText("İlaç ve vitamin")
        compose.onNodeWithText("İlaç ve vitamin").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement(name)
        press(hasText("Kaydet"))

        val add = hasContentDescription("$name, ekle")
        compose.waitUntil(TIMEOUT_MILLIS) { compose.onAllNodes(add).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(add).performScrollTo().performClick()
        compose.waitUntil(TIMEOUT_MILLIS) { compose.onAllNodes(add).fetchSemanticsNodes().isEmpty() }
        pressBack()
        waitFor("Bugün")
    }

    @Test
    fun tabsOpenAndBackReturnsToToday() {
        tab("Bugün").assertIsSelected()

        tab("Takvim").performClick().assertIsSelected()
        pressBack()

        tab("Bugün").assertIsSelected()
        compose.onNode(hasContentDescription("Ayarlar") and hasClickAction()).assertIsDisplayed()
    }

    @Test
    fun screenReadersHearWhichTabItIs() {
        listOf("Bugün", "Takvim", "Spor", "Yemek").forEachIndexed { index, label ->
            val position = tab(label).fetchSemanticsNode().config[SemanticsProperties.CollectionItemInfo]
            assertEquals(label, index, position.columnIndex)
        }
    }

    @Test
    fun captureOpensOverTheTabsAndReturnsToTheSameTab() {
        tab("Takvim").performClick()

        compose.onNodeWithContentDescription("Sesle ekle").performClick()
        compose.onNodeWithContentDescription("Onayla").assertIsNotEnabled()
        tab("Takvim").assertDoesNotExist()

        compose.onNodeWithContentDescription("Vazgeç").performClick()
        tab("Takvim").assertIsSelected()
    }

    @Test
    fun calendarOpensOtherMonthsAndKeepsThePickedDay() {
        val firstOfNextMonth = YearMonth.now().plusMonths(1).atDay(1).toDayText()
        tab("Takvim").performClick()
        waitForText(LocalDate.now().toDayText())

        compose.onNodeWithContentDescription("Sonraki ay").performClick()
        waitForText(firstOfNextMonth)

        tab("Bugün").performClick()
        tab("Takvim").performClick()
        waitForText(firstOfNextMonth)

        compose.onNodeWithContentDescription("Önceki ay").performClick()
        waitForText(LocalDate.now().toDayText())
        compose.onNode(hasContentDescription("Bugün, ", substring = true) and isSelectable()).assertIsSelected()
    }

    @Test
    fun calendarDaysCanBeSwipedAndNewEventsAreForThatDay() {
        val tomorrow = LocalDate.now().plusDays(1)
        tab("Takvim").performClick()
        waitForText(LocalDate.now().toDayText())

        compose.onNodeWithText(LocalDate.now().toDayText()).performTouchInput { swipeLeft() }
        waitForText(tomorrow.toDayText())
        compose.onNode(isSelectable() and isSelected() and hasContentDescription(tomorrow.toDayText(), substring = true))
            .assertExists()

        compose.onNodeWithContentDescription("Sesle ekle").performClick()
        compose.onNodeWithContentDescription("Aklındakini söyle ya da yaz").performTextReplacement("a")
        press(hasContentDescription("Onayla"))
        waitForText(tomorrow.toFullDateText())
    }

    @Test
    fun selectedTabSurvivesActivityRecreation() {
        tab("Takvim").performClick()

        compose.activityRule.scenario.recreate()

        waitFor("Takvim")
        tab("Takvim").assertIsSelected()
    }

    @Test
    fun themeChoiceIsAppliedAndRemembered() {
        compose.onNodeWithContentDescription("Ayarlar").performClick()
        try {
            chooseTheme("Koyu")
            compose.activityRule.scenario.recreate()
            waitForTheme("Koyu")
        } finally {
            chooseTheme("Sistem")
        }

        compose.onNodeWithContentDescription("Geri").performClick()
        tab("Bugün").assertIsSelected()
    }

    @Test
    fun capturedTextBecomesAnEventThatCanBeEditedAndDeleted() {
        val title = "Deneme ${System.nanoTime()}"
        compose.onNodeWithContentDescription("Sesle ekle").performClick()
        compose.onNodeWithContentDescription("Aklındakini söyle ya da yaz").performTextReplacement(title)
        press(hasContentDescription("Onayla"))
        press(hasText("Kaydet"))

        openEvent(title)
        compose.onNodeWithText(title).performTextReplacement("$title yeni")
        press(hasText("Kaydet"))

        openEvent("$title yeni")
        compose.onNodeWithContentDescription("Sil").performClick()

        waitFor("Bugün")
        compose.waitUntil(TIMEOUT_MILLIS) {
            compose.onAllNodes(hasText("$title yeni")).fetchSemanticsNodes().isEmpty()
        }
        press(hasText("Geri al"))
        scrollTo(hasText("$title yeni"))
    }

    @Test
    fun leavingTheFormAsksBeforeChangesAreLost() {
        openForm("Deneme ${System.nanoTime()}")
        press(hasText("Not"))
        waitForText("Not (isteğe bağlı)")
        compose.onNode(hasSetTextAction() and hasText("Not (isteğe bağlı)")).performTextReplacement("a")
        Espresso.closeSoftKeyboard()

        pressBack()
        press(hasText("Düzenlemeye dön"))
        compose.onNodeWithContentDescription("Geri").performClick()
        press(hasText("Kaydetmeden çık"))
        compose.waitUntil(TIMEOUT_MILLIS) {
            compose.onAllNodes(hasContentDescription("Onayla")).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun typingDoesNotNeedTheMicrophone() {
        press(hasContentDescription("Yazarak ekle"))
        waitForText("Örnek: Yarın 18:00’de spor")
        compose.onNode(hasSetTextAction() and isFocused()).performTextReplacement("yarın 18:00'de Deneme")
        press(hasContentDescription("Onayla"))
        waitForText("Yarın, 18:00")
    }

    @Test
    fun aLongPressMovesAndDeletes() {
        val title = "Deneme${System.nanoTime()}"
        openForm("tüm gün $title")
        press(hasText("Kaydet"))

        openMenu(title)
        press(hasText("Yarına al"))
        waitForText("Taşındı: Yarın, tüm gün")
        compose.waitUntil(TIMEOUT_MILLIS) { compose.onAllNodes(hasText(title)).fetchSemanticsNodes().isEmpty() }
        press(hasText("Geri al"))

        openMenu(title)
        press(hasText("Sil"))
        waitForText("Kayıt silindi")
        compose.waitUntil(TIMEOUT_MILLIS) { compose.onAllNodes(hasText(title)).fetchSemanticsNodes().isEmpty() }
        press(hasText("Geri al"))
        waitForText(title)
    }

    @Test
    fun anEventForAnotherDayCanBeShown() {
        val title = "Deneme${System.nanoTime()}"
        openForm("yarin tüm gün $title")
        waitForText("Yarın, tüm gün")
        press(hasText("Kaydet"))

        waitForText("Eklendi: Yarın, tüm gün")
        press(hasText("Göster"))
        // On the last day of a year, the next year follows it.
        waitForText(LocalDate.now().plusDays(1).toDayText(), substring = true)
        // All-day events come first, so there is no need to scroll.
        waitForText(title)
    }

    @Test
    fun shoppingEventOpensItsListAndShowsProgress() {
        val title = "Market ${System.nanoTime()}"
        compose.onNodeWithContentDescription("Sesle ekle").performClick()
        compose.onNodeWithContentDescription("Aklındakini söyle ya da yaz").performTextReplacement(title)
        press(hasContentDescription("Onayla"))
        press(hasText("Kaydet"))

        waitForText("Liste boş. Aşağıya yaz ya da önerilerden seç.")
        waitForText(LocalDate.now().toDayText(), substring = true)
        compose.onNode(hasSetTextAction()).performTextReplacement("2 litre süt, ekmek")
        press(hasContentDescription("Listeye ekle"))
        waitForText("2 litre")
        compose.onNodeWithText("2 litre").assertIsDisplayed()
        press(hasText("Süt") and isToggleable())
        waitForText("1 / 2 alındı", substring = true)
        press(hasText("Kaydet"))

        clickEvent(title)
        waitForText("Süt")
        compose.onNodeWithContentDescription("Düzenle").performClick()
        waitForText("Kaydı düzenle")
        compose.onNodeWithContentDescription("Sil").performClick()
        waitFor("Bugün")
    }

    @Test
    fun searchFindsAPlanAndReturnsToTheResults() {
        val word = "Çiğdem${System.nanoTime()}"
        openForm("yarin $word ara")
        press(hasText("Kaydet"))
        waitFor("Bugün")

        tab("Takvim").performClick()
        press(hasText("Planlarda ara"))
        waitForText("Plan başlığı", substring = true)
        compose.onNode(hasSetTextAction()).performTextReplacement(word.replace("Çiğ", "cig"))
        waitForText("Bugün ve sonrası")
        press(hasText("$word ara"))

        waitForText("Kaydı düzenle")
        press(hasContentDescription("Geri"))
        waitForText("Bugün ve sonrası")
        compose.onNodeWithText("$word ara").assertExists()

        compose.onNode(hasSetTextAction()).performTextReplacement("yokboyle")
        waitForText("“yokboyle” için sonuç yok.")
    }

    @Test
    fun workoutSetsAreLoggedOneByOne() {
        val title = "Spor ${System.nanoTime()}"
        compose.onNodeWithContentDescription("Sesle ekle").performClick()
        compose.onNodeWithContentDescription("Aklındakini söyle ya da yaz").performTextReplacement(title)
        press(hasContentDescription("Onayla"))
        press(hasText("Kaydet"))

        waitForText("Henüz egzersiz yok. Aşağıdan ekleyebilirsin.")
        // Appears once the keyboard has gone.
        press(hasText("Egzersiz ekle"))
        compose.onNode(hasSetTextAction()).performTextReplacement("$title curl")
        waitForText("“$title curl” ekle")
        press(hasText("“$title curl” ekle"))

        waitForText("Set sayısı seç")
        compose.onNodeWithText("Set sayısı seç").performClick()
        waitForText("3 set")
        compose.onNodeWithText("3 set").performClick()
        waitForText("3. set")
        setField("1. set", "Tekrar").performTextReplacement("10")
        setField("1. set", "Kilo (kg)").performTextReplacement("22,5")
        setField("2. set", "Tekrar").performTextReplacement("8")
        waitForText("İlk seti boş olanlara kopyala")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithText("İlk seti boş olanlara kopyala").performScrollTo().performClick()
        compose.waitUntil(TIMEOUT_MILLIS) {
            compose.onAllNodes(hasSetTextAction() and hasText("22,5")).fetchSemanticsNodes().size == 2
        }
        setField("2. set", "Tekrar").assert(hasText("8"))
        setField("3. set", "Tekrar").assert(hasText("10"))

        // The rest between sets counts down until it is stopped.
        press(hasText("Başlat"))
        waitForText("+15 sn")
        press(hasText("Bitir"))
        waitForText("Başlat")

        press(hasText("Hazır antrenman olarak kaydet"))
        compose.onNode(hasSetTextAction() and hasText(title)).performTextReplacement("Gün $title")
        Espresso.closeSoftKeyboard()
        compose.onNode(hasText("Kaydet") and hasAnyAncestor(isDialog())).performClick()
        compose.waitUntil(TIMEOUT_MILLIS) { compose.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() }

        press(hasText("Kaydet"))
        clickEvent(title)
        waitForText("3. set")
        setField("1. set", "Kilo (kg)").assert(hasText("22,5"))

        // Summed up on the health page, which leads back to the workout. Also saved without the button.
        compose.onNodeWithContentDescription("Geri").performClick()
        waitFor("Spor")
        tab("Spor").performClick().assertIsSelected()
        scrollTo(hasText(title))
        waitForText("10 × 22,5 kg, 8 tekrar, 10 × 22,5 kg")
        // The next exercise is added from there, and leaving without one returns there.
        val add = hasContentDescription("$title, egzersiz ekle")
        press(add)
        waitForText("Egzersiz ekle")
        pressBack()
        waitFor("Spor")
        press(add)
        waitForText("Squat")
        press(hasText("Squat"))
        waitForText("2 egzersiz", substring = true)
        press(hasText("Kaydet"))
        waitFor("Spor")
        scrollTo(hasText("Squat"))
        press(hasText(title))
        waitForText("3. set")

        compose.onNodeWithContentDescription("Düzenle").performClick()
        waitForText("Kaydı düzenle")
        compose.onNodeWithContentDescription("Sil").performClick()
        waitFor("Bugün")
    }

    @Test
    fun foodIsAddedToAMealAndCanBeRemoved() {
        val name = "Yemek ${System.nanoTime()}"
        tab("Yemek").performClick()
        scrollTo(hasText("Kahvaltı"))
        compose.onNodeWithContentDescription("Kahvaltı, yemek ekle").performScrollTo().performClick()
        waitForText("Kahvaltılık")
        compose.onNode(hasSetTextAction()).performTextReplacement(name)
        waitForText("“$name” ekle")
        press(hasText("“$name” ekle"))
        waitForText("1 porsiyon")
        compose.onNodeWithContentDescription("Artır").performClick()
        compose.onNode(hasSetTextAction() and hasText("1 porsiyonun kalorisi (kcal)")).performTextReplacement("250")
        listOf("Karb." to "20", "Protein" to "20", "Yağ" to "10").forEach { (label, grams) ->
            compose.onNode(hasSetTextAction() and hasText(label)).performScrollTo().performTextReplacement(grams)
        }
        compose.onNodeWithText("Ekle").performClick()

        waitForText("Karbonhidrat")
        scrollTo(hasText("1,5 porsiyon"))
        compose.onNodeWithText(name).performScrollTo().assert(hasText("375 kcal")).performClick()
        compose.onNodeWithText("Sil").performClick()
        compose.waitUntil(TIMEOUT_MILLIS) { compose.onAllNodes(hasText(name)).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun aPetIsCaredForFromTheProfile() {
        val name = "Pati${System.nanoTime()}"
        waitFor("Bugün")
        compose.onNode(hasContentDescription("Profil") and hasClickAction()).performClick()
        waitForText("Evcil hayvan ekle")
        compose.onNodeWithText("Evcil hayvan ekle").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement(name)
        press(hasText("Kaydet"))
        waitForText(name)
        compose.onNodeWithText(name).performScrollTo().performClick()

        waitForText("Besleme")
        compose.onNodeWithText("Besleme").performScrollTo().performClick()
        press(hasText("Kaydet"))
        waitForText("Her gün, 08:00")
        compose.onNodeWithText("Besleme · $name").assertExists()
        compose.onNodeWithContentDescription("Besleme · $name, bugün yapıldı").performClick().assertIsOn()

        compose.onNodeWithText("Evcil hayvanı sil").performScrollTo().performClick()
        compose.onNodeWithText("Sil").performClick()
        waitForText("Evcil hayvan ekle")
        compose.waitUntil(TIMEOUT_MILLIS) { compose.onAllNodes(hasText(name)).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun aMedicineIsPlannedAndCounted() {
        val name = "İlaç${System.nanoTime()}"
        waitFor("Bugün")
        compose.onNode(hasContentDescription("Profil") and hasClickAction()).performClick()
        press(hasText("Saatinde hatırlatır, kutu bitmeden haber verir"))
        press(hasText("İlaç ekle"))
        compose.onNode(hasSetTextAction() and hasText("İlacın adı")).performTextReplacement(name)
        compose.onNode(hasSetTextAction() and hasText("Elinde kalan (adet)")).performScrollTo().performTextReplacement("4")
        press(hasText("Kaydet"))
        waitForText("4 adet kaldı · 4 günlük kaldı · bitmek üzere", substring = true)

        press(hasText("Yeni kutu ekle"))
        compose.onNode(hasSetTextAction()).performTextReplacement("28")
        press(hasText("Ekle"))
        waitForText("32 adet kaldı · 32 günlük kaldı", substring = true)

        press(hasText(name))
        press(hasText("Sil"))
        press(hasText("Sil"))
        waitForText("Henüz ilaç eklenmedi.", substring = true)
    }

    @Test
    fun aRepeatingPlanShowsItsHistory() {
        val title = "Kitap${System.nanoTime()}"
        openForm("Her gün $title")
        press(hasText("Kaydet"))
        openMenu(title)
        press(hasText("Seri ve geçmiş"))
        waitForText("Şu anki seri")
        waitForText("Her gün", substring = true)
        press(hasContentDescription("Geri"))
        waitFor("Bugün")
    }

    @Test
    fun stepsAreOnlyShownAfterAsking() {
        tab("Spor").performClick()
        scrollTo(hasText("Adımları göster"))
    }

    /** Relies on the sample workouts of debug builds. */
    @Test
    fun progressCanBeSeenForOneExercise() {
        tab("Spor").performClick()
        scrollTo(hasText("Tüm hareketler"))
        press(hasText("Tüm hareketler"))
        press(hasText("Bench press"))
        waitForText("En ağır set", substring = true)
        waitForText("70 kg", substring = true)
    }

    @Test
    fun theWidgetOpensThePlanAndTheVoiceScreen() {
        val title = "Deneme${System.nanoTime()}"
        openForm(title)
        press(hasText("Kaydet"))
        waitFor("Bugün")
        val event = runBlocking {
            val today = LocalDate.now()
            EntryPointAccessors.fromApplication(compose.activity.applicationContext, WidgetEntryPoint::class.java)
                .eventRepository.observeOccurrences(today, today, ZoneId.systemDefault()).first()
                .first { it.event.title == title }.event
        }

        open(WidgetLink.Plan(event.id, LocalDate.now()))
        waitForText("Kaydı düzenle")
        waitForText(title)

        // On top of the form, which may hold changes.
        open(WidgetLink.Capture(isTyping = true, LocalDate.now().plusDays(1)))
        waitForText("Örnek: Yarın 18:00’de spor")
        press(hasContentDescription("Vazgeç"))
        waitForText("Kaydı düzenle")

        // From another app the same request does nothing.
        val foreign = WidgetLink.Capture(isTyping = false).toIntent(compose.activity).setClass(compose.activity, MainActivity::class.java)
        assertNull(WidgetLink.from(foreign))
    }

    /** Saving a reminder would otherwise ask first. */
    private fun allowNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        InstrumentationRegistry.getInstrumentation().run {
            uiAutomation.grantRuntimePermission(targetContext.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /** For buttons that move along with the keyboard or with content that is still loading, where a touch could miss. */
    private fun press(button: SemanticsMatcher) {
        val ready = button and hasClickAction() and isEnabled()
        compose.waitUntil(TIMEOUT_MILLIS) { compose.onAllNodes(ready).fetchSemanticsNodes().size == 1 }
        compose.onNode(ready).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun openForm(sentence: String) {
        compose.onNodeWithContentDescription("Sesle ekle").performClick()
        compose.onNodeWithContentDescription("Aklındakini söyle ya da yaz").performTextReplacement(sentence)
        press(hasContentDescription("Onayla"))
        waitForText("Yeni kayıt")
    }

    private fun open(link: WidgetLink) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = link.toIntent(context)
        assertEquals(link, WidgetLink.from(intent))
        context.startActivity(intent)
    }

    private fun openMenu(title: String) {
        waitFor("Bugün")
        scrollTo(hasText(title))
        compose.onNode(hasText(title) and hasClickAction()).performSemanticsAction(SemanticsActions.OnLongClick)
    }

    private fun setField(set: String, label: String) =
        compose.onNode(hasSetTextAction() and hasContentDescription(set) and hasText(label))

    private fun clickEvent(title: String) {
        waitFor("Bugün")
        scrollTo(hasText(title))
        // A notice may still be in front of it.
        press(hasText(title))
    }

    private fun scrollTo(node: SemanticsMatcher) = compose.waitUntil(TIMEOUT_MILLIS) {
        runCatching { compose.onNode(verticalList).performScrollToNode(node) }.isSuccess
    }

    /** They come after the plans, where the floating bar can lie over them. */
    private fun openLink(text: String) {
        scrollTo(hasText(text))
        compose.onNode(hasText(text) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun openEvent(title: String) {
        clickEvent(title)
        compose.waitUntil(TIMEOUT_MILLIS) {
            compose.onAllNodes(hasText("Kaydı düzenle")).fetchSemanticsNodes().isNotEmpty() &&
                compose.onAllNodes(hasSetTextAction() and hasText(title)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun chooseTheme(label: String) {
        compose.onNode(hasText(label) and isSelectable()).performClick()
        waitForTheme(label)
    }

    private fun waitForTheme(label: String) = compose.waitUntil(TIMEOUT_MILLIS) {
        compose.onAllNodes(hasText(label) and isSelectable() and isSelected())
            .fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitForText(text: String, substring: Boolean = false) = compose.waitUntil(TIMEOUT_MILLIS) {
        compose.onAllNodes(hasText(text, substring = substring)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitFor(tab: String) = compose.waitUntil(TIMEOUT_MILLIS) {
        compose.onAllNodes(hasContentDescription(tab) and isSelectable()).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tab(label: String) = compose.onNode(hasContentDescription(label) and isSelectable())

    private companion object {
        /** The days are a horizontal list of their own. */
        val verticalList = hasScrollToNodeAction() and
            SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        const val TIMEOUT_MILLIS = 15_000L
    }
}
