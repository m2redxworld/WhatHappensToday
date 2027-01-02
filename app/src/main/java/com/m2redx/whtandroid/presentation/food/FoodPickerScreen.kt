package com.m2redx.whtandroid.presentation.food

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.Placeholder
import com.m2redx.whtandroid.core.designsystem.component.fieldName
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.food.FoodCatalog
import com.m2redx.whtandroid.domain.food.FoodGroup
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.Macros
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.domain.model.calorieTotal
import com.m2redx.whtandroid.domain.nameKey
import com.m2redx.whtandroid.presentation.DetailHeader
import com.m2redx.whtandroid.presentation.navigation.FoodPickerRoute

@Composable
fun FoodPickerRoute(
    route: FoodPickerRoute,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FoodPickerViewModel = hiltViewModel<FoodPickerViewModel, FoodPickerViewModel.Factory> {
        it.create(route)
    },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    uiState?.let {
        FoodPickerScreen(
            uiState = it,
            onAdd = { food, halves -> viewModel.add(food, halves, onAdded = onBack) },
            onFailureShown = viewModel::onFailureShown,
            onBack = onBack,
            modifier = modifier,
        )
    }
}

/** The header tells what the meal has so far. */
@Composable
internal fun FoodPickerScreen(
    uiState: FoodPickerUiState,
    onAdd: (Food, Int) -> Unit,
    onFailureShown: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var picked by rememberSaveable(stateSaver = FoodSaver) { mutableStateOf<Food?>(null) }
    val groups = remember(query, uiState.usedFoods, uiState.frequentFoods) {
        FoodCatalog.search(query, uiState.usedFoods, uiState.frequentFoods)
    }
    // Only while looking around; someone who types knows what they ate.
    val suitable = if (query.isBlank()) uiState.suitableFoods else emptyList()
    val shownGroups = remember(groups, suitable) {
        val (frequent, others) = groups.partition { it.isFrequent }
        frequent + listOf(FoodGroup(null, suitable, isSuitable = true)).filter { it.foods.isNotEmpty() } + others
    }
    val isNew = query.isNotBlank() && groups.none { group ->
        group.foods.any { nameKey(it.name) == nameKey(query) }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val failedMessage = stringResource(R.string.form_failed)
    LaunchedEffect(uiState.hasFailed) {
        if (uiState.hasFailed) {
            snackbarHostState.showSnackbar(failedMessage)
            onFailureShown()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
        topBar = {
            val entries = uiState.entries
            DetailHeader(
                title = stringResource(uiState.meal.label),
                details = if (entries.isEmpty()) {
                    emptyList()
                } else {
                    listOf(
                        pluralStringResource(R.plurals.food_count, entries.size, entries.size),
                        caloriesText(entries.calorieTotal().calories),
                    )
                },
                onBack = onBack,
            )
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
            contentPadding = PaddingValues(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Scrolls away with the list, because in landscape the keyboard leaves little room.
            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = contentWidth.fieldName(stringResource(R.string.workout_search_hint)),
                    placeholder = { Placeholder(stringResource(R.string.workout_search_hint)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                )
            }
            if (isNew) {
                item(key = "new") {
                    val name = query.trim()
                    PickerRow(
                        symbolOf = name,
                        name = stringResource(R.string.workout_add_own, name),
                        details = stringResource(R.string.food_own_hint),
                        onClick = { picked = Food(name) },
                        modifier = contentWidth,
                        color = MaterialTheme.colorScheme.primary,
                        warning = conflictText(uiState.habits, name),
                    )
                }
            }
            shownGroups.forEach { group ->
                item(key = "title-${group.title}-${group.isFrequent}-${group.isSuitable}") {
                    Text(
                        text = group.title
                            ?: stringResource(
                                when {
                                    group.isFrequent -> R.string.food_frequent
                                    group.isSuitable -> R.string.food_suitable
                                    else -> R.string.food_used_before
                                },
                            ),
                        modifier = contentWidth
                            .padding(top = 18.dp, bottom = 4.dp)
                            .semantics { heading() },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(group.foods, key = { "food-${group.isSuitable}-${nameKey(it.name)}" }) { food ->
                    PickerRow(
                        symbolOf = food.name,
                        name = food.name,
                        details = listOfNotNull(food.portion, caloriesText(food.calories)).joinToString(" · "),
                        onClick = { picked = food },
                        modifier = contentWidth,
                        warning = conflictText(uiState.habits, food.name),
                    )
                }
            }
        }
    }

    picked?.let { food ->
        FoodDialog(
            food = food,
            initialHalves = 2,
            onSave = { calories, macros, halves ->
                onAdd(food.copy(calories = calories, macros = macros), halves)
                picked = null
                query = ""
            },
            onDismiss = { picked = null },
            warning = conflictText(uiState.habits, food.name),
        )
    }
}

@Composable
private fun PickerRow(
    symbolOf: String,
    name: String,
    details: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    warning: String? = null,
) {
    Row(
        modifier = modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FoodSymbol(symbolOf)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = name, style = MaterialTheme.typography.titleMedium, color = color)
            Text(
                text = details,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (warning != null) {
                Text(
                    text = warning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

private val FoodSaver = listSaver<Food?, Any?>(
    save = { food ->
        if (food == null) {
            emptyList()
        } else {
            listOf(food.name, food.portion, food.calories) +
                food.macros?.run { listOf(carbs, protein, fat) }.orEmpty()
        }
    },
    restore = { saved ->
        val macros = saved.drop(3).map { it as Int }
        Food(
            name = saved[0] as String,
            portion = saved[1] as String?,
            calories = saved[2] as Int?,
            macros = if (macros.isEmpty()) null else Macros(macros[0], macros[1], macros[2]),
        )
    },
)

private val MaxContentWidth = 640.dp

@PreviewLightDark
@Composable
private fun FoodPickerPreview() {
    WhtTheme {
        FoodPickerScreen(FoodPickerUiState(Meal.LUNCH), onAdd = { _, _ -> }, onFailureShown = {}, onBack = {})
    }
}
