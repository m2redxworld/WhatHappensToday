package com.m2redx.whtandroid.presentation.food

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.FoodEntry
import com.m2redx.whtandroid.domain.model.Macros
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.domain.model.NutritionGoal
import com.m2redx.whtandroid.presentation.DayHeader
import com.m2redx.whtandroid.presentation.dateOfPage
import com.m2redx.whtandroid.presentation.rememberDayPagerState
import java.time.LocalDate

/** @param onDateShown called with the day on screen, or null for today. */
@Composable
fun FoodRoute(
    onAddClick: (LocalDate, Meal) -> Unit,
    onDateShown: (LocalDate?) -> Unit,
    snackbarHostState: SnackbarHostState,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    viewModel: FoodViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    uiState?.let { state ->
        LaunchedEffect(state.selectedDate, state.today) {
            onDateShown(state.selectedDate.takeIf { it != state.today })
        }
        val failedMessage = stringResource(R.string.form_failed)
        LaunchedEffect(state.hasFailed) {
            if (state.hasFailed) {
                snackbarHostState.showSnackbar(failedMessage)
                viewModel.onFailureShown()
            }
        }
        FoodScreen(
            uiState = state,
            onDateChange = viewModel::selectDate,
            onAddClick = onAddClick,
            onChange = viewModel::update,
            onRemove = viewModel::remove,
            onAddWater = viewModel::addWater,
            onWaterGoalChange = viewModel::setWaterGoal,
            onGoalChange = viewModel::setGoal,
            onRepeat = viewModel::repeat,
            bottomPadding = bottomPadding,
            modifier = modifier,
        )
    }
}

/**
 * @param onChange gets the id of an entry, the calories and nutrients of one portion and the number of half portions.
 * @param onRepeat gets what was eaten before, to be eaten again on the given day.
 * @param bottomPadding height of whatever floats over the end of the list.
 */
@Composable
internal fun FoodScreen(
    uiState: FoodUiState,
    onDateChange: (LocalDate) -> Unit,
    onAddClick: (LocalDate, Meal) -> Unit,
    onChange: (Long, Int?, Macros?, Int) -> Unit,
    onRemove: (Long) -> Unit,
    onAddWater: (LocalDate, Int) -> Unit,
    onWaterGoalChange: (Int?) -> Unit,
    onGoalChange: (NutritionGoal) -> Unit,
    onRepeat: (LocalDate, List<FoodEntry>) -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
) {
    var editedId by rememberSaveable { mutableStateOf<Long?>(null) }
    uiState.days[uiState.selectedDate]?.find { it.id == editedId }?.let { entry ->
        FoodDialog(
            food = entry.food,
            initialHalves = entry.halfPortions,
            onSave = { calories, macros, halves ->
                onChange(entry.id, calories, macros, halves)
                editedId = null
            },
            onDismiss = { editedId = null },
            onRemove = {
                onRemove(entry.id)
                editedId = null
            },
        )
    }

    var isSettingGoal by rememberSaveable { mutableStateOf(false) }
    if (isSettingGoal) {
        GoalDialog(
            goal = uiState.goal,
            body = uiState.body,
            bodyGoal = uiState.bodyGoal,
            today = uiState.today,
            onSave = {
                isSettingGoal = false
                onGoalChange(it)
            },
            onDismiss = { isSettingGoal = false },
        )
    }
    HorizontalPager(
        state = rememberDayPagerState(uiState.selectedDate, onDateChange),
        modifier = modifier.fillMaxSize(),
        key = { it },
    ) { page ->
        val date = dateOfPage(page)
        val contentWidth = Modifier
            .widthIn(max = MaxContentWidth)
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding + 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "header") {
                DayHeader(
                    title = stringResource(R.string.food_title),
                    date = date,
                    today = uiState.today,
                    onTodayClick = { onDateChange(uiState.today) },
                    modifier = contentWidth,
                )
            }
            uiState.days[date]?.let { entries ->
                // Nothing has been drunk on a day that is still to come.
                if (date <= uiState.today) {
                    item(key = "water") {
                        WaterCard(
                            glasses = uiState.water,
                            date = date,
                            goal = uiState.waterGoal,
                            onAdd = { onAddWater(date, it) },
                            onGoalChange = onWaterGoalChange,
                            modifier = contentWidth,
                        )
                    }
                }
                item(key = "total") {
                    DayTotalCard(entries, uiState.goal, onGoalClick = { isSettingGoal = true }, modifier = contentWidth)
                }
                item(key = "meals") {
                    MealsCard(
                        entries = entries,
                        onAddClick = { onAddClick(date, it) },
                        onEntryClick = { editedId = it.id },
                        lastMeal = { meal ->
                            // Nobody knows yet what will be eaten.
                            if (date <= uiState.today) uiState.days.lastMeal(date, meal) else emptyList()
                        },
                        onRepeatClick = { onRepeat(date, it) },
                        modifier = contentWidth,
                    )
                }
            }
        }
    }
}

private val MaxContentWidth = 640.dp

@PreviewLightDark
@Composable
private fun FoodPreview() {
    val today = LocalDate.of(2026, 12, 24)
    WhtTheme {
        Surface {
            FoodScreen(
                uiState = FoodUiState(today, today, LoadedFood(today, today)),
                onDateChange = {},
                onAddClick = { _, _ -> },
                onChange = { _, _, _, _ -> },
                onRemove = {},
                onAddWater = { _, _ -> },
                onWaterGoalChange = {},
                onGoalChange = {},
                onRepeat = { _, _ -> },
            )
        }
    }
}
