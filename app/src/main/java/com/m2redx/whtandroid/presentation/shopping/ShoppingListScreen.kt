package com.m2redx.whtandroid.presentation.shopping

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.fieldName
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.designsystem.theme.brandColors
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.domain.model.ShoppingItem
import com.m2redx.whtandroid.presentation.DetailHeader
import com.m2redx.whtandroid.presentation.navigation.ShoppingListRoute
import java.time.LocalDate

@Composable
fun ShoppingListRoute(
    route: ShoppingListRoute,
    onBack: () -> Unit,
    onEditEvent: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ShoppingListViewModel = hiltViewModel<ShoppingListViewModel, ShoppingListViewModel.Factory> {
        it.create(route)
    },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ShoppingListScreen(
        uiState = uiState,
        input = viewModel.input,
        actions = ShoppingListActions(
            onInputChange = viewModel::onInputChange,
            onAddInput = viewModel::addInput,
            onSuggestionClick = viewModel::addSuggestion,
            onCheckedChange = viewModel::setChecked,
            onItemEdit = viewModel::edit,
            onItemRemove = viewModel::remove,
            onTakeLeftovers = viewModel::takeLeftovers,
            onFailureShown = viewModel::onFailureShown,
            onBack = onBack,
            onSaveClick = { viewModel.finish(onBack) },
            onEditEvent = onEditEvent,
        ),
        modifier = modifier,
    )
}

class ShoppingListActions(
    val onInputChange: (String) -> Unit = {},
    val onAddInput: () -> Unit = {},
    val onSuggestionClick: (String) -> Unit = {},
    val onCheckedChange: (ShoppingItem, Boolean) -> Unit = { _, _ -> },
    /** Gets the new name and quantity. */
    val onItemEdit: (ShoppingItem, String, String) -> Unit = { _, _, _ -> },
    val onItemRemove: (ShoppingItem) -> Unit = {},
    val onTakeLeftovers: () -> Unit = {},
    val onFailureShown: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onSaveClick: () -> Unit = {},
    val onEditEvent: () -> Unit = {},
)

/** @param uiState null while loading. */
@Composable
fun ShoppingListScreen(
    uiState: ShoppingListUiState?,
    input: String,
    actions: ShoppingListActions,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val failedMessage = stringResource(R.string.timeline_update_failed)
    LaunchedEffect(uiState?.hasFailed) {
        if (uiState?.hasFailed == true) {
            snackbarHostState.showSnackbar(failedMessage)
            actions.onFailureShown()
        }
    }
    var editedId by rememberSaveable { mutableStateOf<String?>(null) }
    // In landscape the keyboard leaves room for little more than the text field.
    val isHeaderFixed = LocalWindowInfo.current.containerDpSize.height >= FixedHeaderMinHeight

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
        topBar = { if (isHeaderFixed) Header(uiState, actions) },
        bottomBar = {
            if (uiState != null) {
                val canSave = isHeaderFixed && (uiState.items.isNotEmpty() || input.isNotBlank())
                InputBar(
                    input = input,
                    suggestions = uiState.suggestions,
                    onInputChange = actions.onInputChange,
                    onAddInput = actions.onAddInput,
                    onSuggestionClick = actions.onSuggestionClick,
                    onSaveClick = if (canSave) actions.onSaveClick else null,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        val contentWidth = Modifier
            .widthIn(max = MaxContentWidth)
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
            if (!isHeaderFixed) item(key = "header") { Header(uiState, actions) }
            if (uiState == null) return@LazyColumn
            if (uiState.leftovers.isNotEmpty()) {
                item(key = "leftovers") {
                    Leftovers(uiState.leftovers, actions.onTakeLeftovers, contentWidth.padding(bottom = 12.dp))
                }
            }
            if (uiState.items.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(R.string.shopping_empty),
                        modifier = contentWidth.padding(vertical = 24.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(uiState.items, key = { it.id }) { item ->
                ItemRow(
                    item = item,
                    onCheckedChange = { actions.onCheckedChange(item, it) },
                    onEditClick = { editedId = item.id },
                    modifier = contentWidth.animateItem(),
                )
            }
        }
    }

    uiState?.items?.find { it.id == editedId }?.let { item ->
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
}

@Composable
private fun Header(uiState: ShoppingListUiState?, actions: ShoppingListActions) {
    val items = uiState?.items.orEmpty()
    val progress = when {
        items.isEmpty() -> null
        items.all { it.isChecked } -> stringResource(R.string.shopping_all_done)
        else -> stringResource(R.string.shopping_progress, items.count { it.isChecked }, items.size)
    }
    DetailHeader(
        title = uiState?.title.orEmpty(),
        details = listOfNotNull(uiState?.date?.toDayText(), progress),
        onBack = actions.onBack,
        onEdit = actions.onEditEvent,
    )
}

@Composable
private fun Leftovers(items: List<ShoppingItem>, onTake: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.brandColors.summaryCard,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(modifier = Modifier.padding(start = 20.dp, top = 16.dp, end = 12.dp, bottom = 8.dp)) {
            Text(text = stringResource(R.string.shopping_leftovers), style = MaterialTheme.typography.titleMedium)
            Text(
                text = items.joinToString { it.name },
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = onTake, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.shopping_take_leftovers))
            }
        }
    }
}

@Composable
internal fun ItemRow(
    item: ShoppingItem,
    onCheckedChange: (Boolean) -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.small)
                .toggleable(value = item.isChecked, role = Role.Checkbox, onValueChange = onCheckedChange)
                .heightIn(min = 52.dp)
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = item.isChecked, onCheckedChange = null)
            Text(
                text = item.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = if (item.isChecked) mutedColor else MaterialTheme.colorScheme.onBackground,
                textDecoration = if (item.isChecked) TextDecoration.LineThrough else null,
            )
            if (item.quantity != null) {
                Text(text = item.quantity, style = MaterialTheme.typography.bodyMedium, color = mutedColor)
            }
        }
        IconButton(onClick = onEditClick) {
            Icon(
                painter = painterResource(R.drawable.ic_edit),
                contentDescription = stringResource(R.string.shopping_edit_item, item.name),
                tint = mutedColor,
            )
        }
    }
}

/** @param onSaveClick null leaves the button out. */
@Composable
internal fun InputBar(
    input: String,
    suggestions: List<String>,
    onInputChange: (String) -> Unit,
    onAddInput: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onSaveClick: (() -> Unit)?,
) {
    val suggestionsState = rememberLazyListState()
    // The best suggestions are at the start.
    LaunchedEffect(suggestions) { suggestionsState.scrollToItem(0) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
                .padding(bottom = 12.dp),
        ) {
            LazyRow(
                state = suggestionsState,
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(suggestions, key = { it }) { product ->
                    SuggestionChip(onClick = { onSuggestionClick(product) }, label = { Text(product) })
                }
            }
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChange,
                    modifier = Modifier
                        .weight(1f)
                        .fieldName(stringResource(R.string.shopping_input)),
                    placeholder = { Text(stringResource(R.string.shopping_input_hint)) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    // Replaces the default, which would close the keyboard after every product.
                    keyboardActions = KeyboardActions(onDone = { onAddInput() }),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                )
                FilledIconButton(onClick = onAddInput, enabled = input.isNotBlank()) {
                    Icon(painterResource(R.drawable.ic_add), stringResource(R.string.shopping_add))
                }
            }
            if (onSaveClick != null) {
                Button(
                    onClick = onSaveClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, top = 10.dp, end = 20.dp)
                        .heightIn(min = 52.dp),
                ) { Text(text = stringResource(R.string.action_save), style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

@Composable
internal fun ItemDialog(
    item: ShoppingItem,
    onSave: (name: String, quantity: String) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(item.name) }
    var quantity by rememberSaveable { mutableStateOf(item.quantity.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shopping_item_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.shopping_item_name)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text(stringResource(R.string.shopping_item_quantity)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, quantity) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onRemove) {
                Text(stringResource(R.string.shopping_remove), color = MaterialTheme.colorScheme.error)
            }
        },
    )
}

private val MaxContentWidth = 640.dp
private val FixedHeaderMinHeight = 480.dp

@PreviewLightDark
@Composable
private fun ShoppingListPreview() {
    WhtTheme {
        ShoppingListScreen(
            uiState = ShoppingListUiState(
                title = "Haftalık market",
                date = LocalDate.of(2026, 12, 26),
                items = listOf(
                    ShoppingItem("1", "Süt", "2 litre", isChecked = false),
                    ShoppingItem("2", "Ekmek", null, isChecked = true),
                ),
                suggestions = listOf("Yumurta", "Peynir"),
            ),
            input = "",
            actions = ShoppingListActions(),
        )
    }
}
