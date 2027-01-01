package com.m2redx.whtandroid.presentation.sharedlist

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.RoundIconButton
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.ListMember
import com.m2redx.whtandroid.domain.model.SharedListState
import com.m2redx.whtandroid.domain.model.ShoppingItem
import com.m2redx.whtandroid.presentation.DetailHeader
import com.m2redx.whtandroid.presentation.shopping.InputBar
import com.m2redx.whtandroid.presentation.shopping.ItemDialog
import com.m2redx.whtandroid.presentation.shopping.ItemRow
import com.m2redx.whtandroid.presentation.workout.ConfirmDialog

@Composable
fun SharedListRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: SharedListViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SharedListScreen(
        uiState = uiState,
        input = viewModel.input,
        actions = SharedListActions(
            onCreate = viewModel::create,
            onJoin = viewModel::join,
            onInvite = viewModel::invite,
            onInviteClosed = viewModel::onInviteClosed,
            onMemberRemove = viewModel::removeMember,
            onLeave = viewModel::leave,
            onProblemShown = viewModel::onProblemShown,
            onInputChange = viewModel::onInputChange,
            onAddInput = viewModel::addInput,
            onSuggestionClick = viewModel::addSuggestion,
            onCheckedChange = viewModel::setChecked,
            onItemEdit = viewModel::edit,
            onItemRemove = viewModel::remove,
            onCheckedRemove = viewModel::removeChecked,
            onBack = onBack,
        ),
        modifier = modifier,
    )
}

class SharedListActions(
    /** Gets the name of the user. */
    val onCreate: (String) -> Unit = {},
    /** Gets the code and the name of the user. */
    val onJoin: (String, String) -> Unit = { _, _ -> },
    val onInvite: () -> Unit = {},
    val onInviteClosed: () -> Unit = {},
    val onMemberRemove: (ListMember) -> Unit = {},
    val onLeave: () -> Unit = {},
    val onProblemShown: () -> Unit = {},
    val onInputChange: (String) -> Unit = {},
    val onAddInput: () -> Unit = {},
    val onSuggestionClick: (String) -> Unit = {},
    val onCheckedChange: (ShoppingItem, Boolean) -> Unit = { _, _ -> },
    /** Gets the new name and quantity. */
    val onItemEdit: (ShoppingItem, String, String) -> Unit = { _, _, _ -> },
    val onItemRemove: (ShoppingItem) -> Unit = {},
    val onCheckedRemove: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** @param uiState null while loading. */
@Composable
internal fun SharedListScreen(
    uiState: SharedListUiState?,
    input: String,
    actions: SharedListActions,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val problem = uiState?.problem
    val message = when (problem) {
        SharedListProblem.WRONG_CODE -> stringResource(R.string.shared_wrong_code)
        SharedListProblem.NO_CONNECTION -> stringResource(R.string.shared_no_connection)
        SharedListProblem.FAILED -> stringResource(R.string.timeline_update_failed)
        null -> null
    }
    var arePeopleOpen by rememberSaveable { mutableStateOf(false) }
    // A dialog would cover the message, so it tells by itself.
    if (!arePeopleOpen) {
        LaunchedEffect(message) {
            if (message != null) {
                snackbarHostState.showSnackbar(message)
                actions.onProblemShown()
            }
        }
    }
    var editedId by rememberSaveable { mutableStateOf<String?>(null) }
    var isRemovingChecked by rememberSaveable { mutableStateOf(false) }
    val list = uiState?.list as? SharedListState.Joined
    // In landscape the keyboard leaves room for little more than the text field.
    val isHeaderFixed = LocalWindowInfo.current.containerDpSize.height >= 480.dp
    val header = @Composable { Header(list, onPeopleClick = { arePeopleOpen = true }, actions.onBack) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
        topBar = { if (isHeaderFixed) header() },
        bottomBar = {
            if (list != null) {
                InputBar(input, uiState.suggestions, actions.onInputChange, actions.onAddInput, actions.onSuggestionClick, onSaveClick = null)
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        val contentWidth = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!isHeaderFixed) item(key = "header") { header() }
            if (uiState != null && list == null) {
                item(key = "start") {
                    StartOrJoin(
                        initialName = uiState.name,
                        wasRemoved = (uiState.list as? SharedListState.None)?.wasRemoved == true,
                        isWorking = uiState.isWorking,
                        onCreate = actions.onCreate,
                        onJoin = actions.onJoin,
                        modifier = contentWidth.padding(vertical = 12.dp),
                    )
                }
            }
            if (list == null) return@LazyColumn
            if (list.items.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(R.string.shopping_empty),
                        modifier = contentWidth.padding(vertical = 24.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(list.items, key = { it.id }) { item ->
                ItemRow(
                    item = item,
                    onCheckedChange = { actions.onCheckedChange(item, it) },
                    onEditClick = { editedId = item.id },
                    modifier = contentWidth.animateItem(),
                )
            }
            if (list.items.any { it.isChecked }) {
                item(key = "clear") {
                    TextButton(onClick = { isRemovingChecked = true }) { Text(stringResource(R.string.shared_remove_checked)) }
                }
            }
        }
    }

    if (list == null) return
    list.items.find { it.id == editedId }?.let { item ->
        ItemDialog(
            item = item,
            onSave = { name, quantity ->
                editedId = null
                actions.onItemEdit(item, name, quantity)
            },
            onRemove = {
                editedId = null
                actions.onItemRemove(item)
            },
            onDismiss = { editedId = null },
        )
    }
    if (isRemovingChecked) {
        ConfirmDialog(
            title = stringResource(R.string.shared_remove_checked_title),
            text = stringResource(R.string.shared_remove_checked_body),
            onConfirm = {
                isRemovingChecked = false
                actions.onCheckedRemove()
            },
            onDismiss = { isRemovingChecked = false },
        )
    }
    if (arePeopleOpen) {
        PeopleDialog(
            list = list,
            invite = uiState.invite,
            isWorking = uiState.isWorking,
            problem = message,
            actions = actions,
            onDismiss = {
                arePeopleOpen = false
                actions.onInviteClosed()
                actions.onProblemShown()
            },
        )
    }
}

/** @param list null while there is none. */
@Composable
private fun Header(list: SharedListState.Joined?, onPeopleClick: () -> Unit, onBack: () -> Unit) {
    val items = list?.items.orEmpty()
    val progress = when {
        items.isEmpty() -> null
        items.all { it.isChecked } -> stringResource(R.string.shopping_all_done)
        else -> stringResource(R.string.shopping_progress, items.count { it.isChecked }, items.size)
    }
    val people = list?.members?.let { pluralStringResource(R.plurals.shared_people_count, it.size, it.size) }
    DetailHeader(
        title = stringResource(R.string.shared_title),
        details = listOfNotNull(people, progress),
        onBack = onBack,
        actions = {
            if (list != null) RoundIconButton(R.drawable.ic_person, stringResource(R.string.shared_people), onPeopleClick)
        },
    )
}

@PreviewLightDark
@Composable
private fun SharedListPreview() {
    WhtTheme {
        SharedListScreen(
            uiState = SharedListUiState(
                SharedListState.Joined(
                    items = listOf(ShoppingItem("1", "Süt", "2 litre", isChecked = false), ShoppingItem("2", "Ekmek", null, isChecked = true)),
                    members = listOf(ListMember("a", "Ayşe", isMe = true, isOwner = true), ListMember("b", "Can", isMe = false, isOwner = false)),
                ),
                suggestions = listOf("Yumurta", "Peynir"),
            ),
            input = "",
            actions = SharedListActions(),
        )
    }
}

@PreviewLightDark
@Composable
private fun StartPreview() {
    WhtTheme { SharedListScreen(SharedListUiState(SharedListState.None(), name = "Ayşe"), input = "", actions = SharedListActions()) }
}
