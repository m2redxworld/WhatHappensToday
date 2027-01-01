package com.m2redx.whtandroid.presentation.sharedlist

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.ListInvite
import com.m2redx.whtandroid.domain.model.ListMember
import com.m2redx.whtandroid.domain.model.SharedListState
import com.m2redx.whtandroid.domain.model.ShoppingItem
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SharedListScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val done = mutableListOf<String>()
    private val state = mutableStateOf(SharedListUiState(SharedListState.None(), name = "Ayşe"))
    private val ayse = ListMember("a", "Ayşe", isMe = true, isOwner = true)
    private val can = ListMember("c", "Can", isMe = false, isOwner = false)

    private fun show() = compose.setContent {
        WhtTheme {
            SharedListScreen(
                uiState = state.value,
                input = "",
                actions = SharedListActions(
                    onCreate = { done += "create $it" },
                    onJoin = { code, name -> done += "join $code $name" },
                    onInvite = { state.value = state.value.copy(invite = ListInvite("ABCD2345", Instant.EPOCH)) },
                    onMemberRemove = { done += "remove ${it.name}" },
                    onLeave = { done += "leave" },
                    onCheckedRemove = { done += "clear" },
                ),
            )
        }
    }

    @Test
    fun aListIsStartedOrJoined() {
        show()
        compose.onNodeWithText("Listeye katıl").assertIsNotEnabled()
        compose.onNodeWithText("Listedeki adın").performTextReplacement("Can")
        compose.onNodeWithText("Davet kodu").performTextInput("ABCD-2345")
        compose.onNodeWithText("Listeye katıl").performScrollTo().performClick()
        compose.onNodeWithText("Yeni ortak liste aç").performScrollTo().performClick()
        assertEquals(listOf("join ABCD-2345 Can", "create Can"), done)
    }

    @Test
    fun peopleAreInvitedAndRemoved() {
        state.value = SharedListUiState(SharedListState.Joined(emptyList(), listOf(ayse, can)))
        show()
        compose.onNodeWithText("2 kişi").assertIsDisplayed()
        compose.onNodeWithContentDescription("Listedekiler").performClick()
        compose.onNodeWithText("Ayşe (sen)").assertIsDisplayed()
        compose.onNodeWithText("Birini davet et").performClick()
        compose.onNodeWithContentDescription("Davet kodu: A B C D 2 3 4 5").assertIsDisplayed()

        compose.onNodeWithContentDescription("Can, listeden çıkar").performClick()
        compose.onNodeWithText("Çıkar").performClick()
        compose.onNodeWithText("Listeden çık").performClick()
        compose.onNodeWithText("Çık").performClick()
        assertEquals(listOf("remove Can", "leave"), done)
    }

    @Test
    fun onlyTheOwnerRemovesOthers() {
        state.value = SharedListUiState(SharedListState.Joined(emptyList(), listOf(ayse.copy(isOwner = false), can.copy(isOwner = true))))
        show()
        compose.onNodeWithContentDescription("Listedekiler").performClick()
        compose.onNodeWithText("Can").assertIsDisplayed()
        compose.onNodeWithContentDescription("Can, listeden çıkar").assertDoesNotExist()
    }

    @Test
    fun whatWasBoughtIsClearedAfterAsking() {
        state.value = SharedListUiState(
            SharedListState.Joined(listOf(ShoppingItem("1", "Süt", null, isChecked = true)), listOf(ayse)),
        )
        show()
        compose.onNodeWithText("Alınanları listeden kaldır").performClick()
        assertEquals(emptyList<String>(), done)
        compose.onNodeWithText("Sil").performClick()
        assertEquals(listOf("clear"), done)
    }
}
