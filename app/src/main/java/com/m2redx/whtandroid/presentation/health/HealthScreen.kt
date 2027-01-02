package com.m2redx.whtandroid.presentation.health

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.EmptyCard
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.health.DayWorkout
import com.m2redx.whtandroid.domain.health.WorkoutTotals
import com.m2redx.whtandroid.domain.health.totals
import com.m2redx.whtandroid.domain.model.BasalMetabolism
import com.m2redx.whtandroid.domain.model.BodyGoal
import com.m2redx.whtandroid.domain.model.Exercise
import com.m2redx.whtandroid.domain.model.StepsAccess
import com.m2redx.whtandroid.domain.model.WeightEntry
import com.m2redx.whtandroid.presentation.DayHeader
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.dateOfPage
import com.m2redx.whtandroid.presentation.rememberDayPagerState
import com.m2redx.whtandroid.presentation.steps.StepsActions
import com.m2redx.whtandroid.presentation.steps.StepsCard
import com.m2redx.whtandroid.presentation.steps.StepsUiState
import com.m2redx.whtandroid.presentation.steps.rememberStepsActions
import com.m2redx.whtandroid.presentation.toItem
import com.m2redx.whtandroid.presentation.workout.ExerciseImage
import com.m2redx.whtandroid.presentation.workout.distanceText
import com.m2redx.whtandroid.presentation.workout.durationText
import com.m2redx.whtandroid.presentation.workout.figureOf
import com.m2redx.whtandroid.presentation.workout.setText
import java.time.LocalDate
import java.time.ZoneId

/** @param onDateShown called with the day on screen, or null for today. */
@Composable
fun HealthRoute(
    onEventClick: (EventItem) -> Unit,
    onAddWorkoutClick: (LocalDate) -> Unit,
    onAddExerciseClick: (EventItem) -> Unit,
    onAddInfoClick: () -> Unit,
    onDateShown: (LocalDate?) -> Unit,
    snackbarHostState: SnackbarHostState,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    viewModel: HealthViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val steps by viewModel.steps.collectAsStateWithLifecycle()
    val basal by viewModel.basal.collectAsStateWithLifecycle()
    val weights by viewModel.weights.collectAsStateWithLifecycle()
    val goal by viewModel.goal.collectAsStateWithLifecycle()
    val hasWeightFailed by viewModel.hasWeightFailed.collectAsStateWithLifecycle()
    val weightFailedMessage = stringResource(R.string.weight_failed)
    LaunchedEffect(hasWeightFailed) {
        if (hasWeightFailed) {
            snackbarHostState.showSnackbar(weightFailedMessage)
            viewModel.onWeightFailureShown()
        }
    }
    val stepsActions = rememberStepsActions(onAnswer = viewModel::onStepsAnswer)
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshSteps()
        onPauseOrDispose {}
    }
    uiState?.let { state ->
        LaunchedEffect(state.selectedDate, state.today) {
            onDateShown(state.selectedDate.takeIf { it != state.today })
        }
        HealthScreen(
            uiState = state,
            history = history,
            steps = steps,
            stepsActions = stepsActions,
            basal = basal,
            weights = weights,
            goal = goal,
            onWeightChange = viewModel::setWeight,
            onDateChange = viewModel::selectDate,
            onEventClick = onEventClick,
            onAddWorkoutClick = onAddWorkoutClick,
            onAddExerciseClick = onAddExerciseClick,
            onAddInfoClick = onAddInfoClick,
            bottomPadding = bottomPadding,
            modifier = modifier,
        )
    }
}

/** @param bottomPadding height of whatever floats over the end of the list. */
@Composable
fun HealthScreen(
    uiState: HealthUiState,
    history: WorkoutHistory?,
    steps: StepsUiState?,
    stepsActions: StepsActions,
    basal: BasalMetabolism?,
    weights: List<WeightEntry>?,
    onWeightChange: (LocalDate, Double?) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onEventClick: (EventItem) -> Unit,
    onAddWorkoutClick: (LocalDate) -> Unit,
    onAddExerciseClick: (EventItem) -> Unit,
    onAddInfoClick: () -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
    goal: BodyGoal = BodyGoal(),
) {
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
                    title = stringResource(R.string.nav_health),
                    date = date,
                    today = uiState.today,
                    onTodayClick = { onDateChange(uiState.today) },
                    modifier = contentWidth,
                )
            }
            val workouts = uiState.workouts[date]
            if (workouts != null) {
                item(key = "workouts") {
                    val title = stringResource(R.string.health_workouts)
                    if (workouts.isEmpty()) {
                        EmptyCard(
                            title = title,
                            modifier = contentWidth,
                            action = stringResource(R.string.health_add_workout),
                            onClick = { onAddWorkoutClick(date) },
                        )
                    } else {
                        CardSection(title = title, modifier = contentWidth) {
                            Totals(workouts.totals())
                            workouts.forEachIndexed { index, workout ->
                                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Workout(workout, uiState.zone, onEventClick, onAddExerciseClick)
                            }
                        }
                    }
                }
                if (history != null) {
                    item(key = "progress") { ProgressCard(history, modifier = contentWidth) }
                }
            }
            if (steps != null && date <= uiState.today) {
                item(key = "steps") {
                    StepsCard(steps, date, stepsActions, onDateChange, modifier = contentWidth)
                }
            }
            if (weights != null && date <= uiState.today) {
                item(key = "weight") {
                    WeightCard(weights, date, onChange = { onWeightChange(date, it) }, modifier = contentWidth, goal = goal)
                }
            }
            if (basal != null) {
                item(key = "basal") { BasalCard(basal, onAddInfoClick, modifier = contentWidth) }
            }
        }
    }
}

/** Leaves out what was not done; shows nothing before the first set. */
@Composable
private fun Totals(totals: WorkoutTotals) {
    if (totals.exercises == 0) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Total(totals.exercises.toString(), stringResource(R.string.health_total_exercises))
        if (totals.sets > 0) Total(totals.sets.toString(), stringResource(R.string.health_total_sets))
        if (totals.seconds > 0) Total(durationText(totals.seconds), stringResource(R.string.health_total_duration))
        if (totals.meters > 0) Total(distanceText(totals.meters), stringResource(R.string.health_total_distance))
    }
}

@Composable
private fun Total(value: String, label: String) {
    Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Text(text = value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Workout(workout: DayWorkout, zone: ZoneId, onClick: (EventItem) -> Unit, onAddClick: (EventItem) -> Unit) {
    val item = workout.occurrence.toItem(zone)
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(
                onClickLabel = stringResource(R.string.workout_open),
                role = Role.Button,
                onClick = { onClick(item) },
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = item.event.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = item.startTime?.toTimeText() ?: stringResource(R.string.event_all_day),
                style = MaterialTheme.typography.bodyMedium,
                color = mutedColor,
            )
            IconButton(onClick = { onAddClick(item) }) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.workout_add_exercise_to, item.event.title),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (workout.exercises.isEmpty()) {
            Text(
                text = stringResource(R.string.health_no_exercises),
                style = MaterialTheme.typography.bodyMedium,
                color = mutedColor,
            )
        }
        workout.exercises.forEach { ExerciseRow(it) }
    }
}

@Composable
private fun ExerciseRow(exercise: Exercise) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        ExerciseImage(figure = figureOf(exercise.name, exercise.kind), size = 48.dp)
        Column {
            Text(text = exercise.name, style = MaterialTheme.typography.bodyLarge)
            val sets = exercise.doneSets.map { setText(it) }
            Text(
                text = if (sets.isEmpty()) stringResource(R.string.health_not_done) else sets.joinToString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val MaxContentWidth = 640.dp

@PreviewLightDark
@Composable
private fun HealthPreview() {
    val today = LocalDate.of(2026, 12, 24)
    WhtTheme {
        Surface {
            HealthScreen(
                uiState = HealthUiState(
                    today = today,
                    selectedDate = today,
                    workouts = LoadedWorkouts(today, today),
                    zone = ZoneId.systemDefault(),
                ),
                history = WorkoutHistory(today.minusDays(29), today, emptyList()),
                steps = StepsUiState(StepsAccess.ALLOWED, mapOf(today to 6_240L)),
                stepsActions = StepsActions(),
                basal = BasalMetabolism.Known(1_648),
                weights = emptyList(),
                onWeightChange = { _, _ -> },
                onDateChange = {},
                onEventClick = {},
                onAddWorkoutClick = {},
                onAddExerciseClick = {},
                onAddInfoClick = {},
            )
        }
    }
}
