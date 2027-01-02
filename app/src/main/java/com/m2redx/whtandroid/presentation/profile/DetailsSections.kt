package com.m2redx.whtandroid.presentation.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.domain.model.BodyGoal
import com.m2redx.whtandroid.domain.model.DailyNeed
import com.m2redx.whtandroid.domain.model.DayRhythm
import com.m2redx.whtandroid.domain.model.EatingHabits
import com.m2redx.whtandroid.domain.model.HealthInfo
import com.m2redx.whtandroid.domain.model.NutritionGoal
import com.m2redx.whtandroid.domain.model.WeightAim
import com.m2redx.whtandroid.presentation.health.toNumberText

/**
 * A value that does not fit beside its label goes below it.
 *
 * @param value null while it is not known; the line stays, so that it can be filled in later.
 */
@Composable
internal fun InfoRow(@StringRes label: Int, value: String?, onEdit: () -> Unit) = FlowRow(
    modifier = Modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.small)
        .clickable(role = Role.Button, onClick = onEdit)
        .heightIn(min = 48.dp)
        // Keeps rows of more than one line apart.
        .padding(vertical = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalArrangement = Arrangement.Center,
    itemVerticalAlignment = Alignment.CenterVertically,
) {
    Text(
        text = stringResource(label),
        modifier = Modifier.padding(end = 12.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = value ?: stringResource(R.string.body_add),
        style = MaterialTheme.typography.bodyLarge,
        color = if (value == null) MaterialTheme.colorScheme.primary else Color.Unspecified,
    )
}

/**
 * @param current the goal on the food screen, which only changes when the user says so.
 * @param onUse makes the estimate that goal.
 */
@Composable
internal fun GoalSection(
    goal: BodyGoal,
    need: DailyNeed,
    current: NutritionGoal,
    onEdit: () -> Unit,
    onUse: (NutritionGoal) -> Unit,
) = CardSection(title = stringResource(R.string.body_goal_title)) {
    Column {
        InfoRow(R.string.body_goal_activity, goal.activity?.let { stringResource(it.label) }, onEdit)
        InfoRow(R.string.body_goal_aim, goal.aim?.let { stringResource(it.label) }, onEdit)
        if (goal.aim == WeightAim.LOSE || goal.aim == WeightAim.GAIN) {
            val target = goal.targetWeightKg?.let { stringResource(R.string.body_kg, it.toWeightText()) }
            InfoRow(R.string.body_goal_target, target, onEdit)
        }
    }
    when (need) {
        is DailyNeed.Known -> {
            Column {
                val calories = need.goal.calories ?: need.need
                Text(
                    text = stringResource(R.string.need_goal, calories.toDouble().toNumberText(), need.goal.protein ?: 0),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Note(
                    when {
                        need.aim != WeightAim.KEEP ->
                            stringResource(R.string.need_to_keep, need.need.toDouble().toNumberText())
                        goal.aim == WeightAim.LOSE || goal.aim == WeightAim.GAIN -> stringResource(R.string.need_reached)
                        else -> stringResource(R.string.need_keeps)
                    },
                )
                Note(stringResource(R.string.need_no_advice))
            }
            if (current == need.goal) {
                Note(stringResource(R.string.need_in_use))
            } else {
                TextButton(onClick = { onUse(need.goal) }, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.need_use))
                }
            }
        }
        DailyNeed.MissingInfo -> Note(stringResource(R.string.need_missing))
        DailyNeed.AdultsOnly -> Note(stringResource(R.string.basal_adults_only))
        DailyNeed.Underweight -> Note(stringResource(R.string.need_underweight))
    }
}

@Composable
internal fun EatingSection(eating: EatingHabits, onEdit: () -> Unit) =
    CardSection(title = stringResource(R.string.eating_title)) {
        Column {
            InfoRow(R.string.eating_diet, eating.diet?.let { stringResource(it.label) }, onEdit)
            val allergens = eating.allergens.sorted().map { stringResource(it.label) }
            InfoRow(R.string.eating_allergens, allergens.asList(), onEdit)
            InfoRow(R.string.eating_avoided, eating.avoided.asList(), onEdit)
        }
    }

@Composable
internal fun RhythmSection(rhythm: DayRhythm, onEdit: () -> Unit) =
    CardSection(title = stringResource(R.string.rhythm_page_title)) {
        Column {
            InfoRow(R.string.rhythm_sleep, spanText(rhythm.bedtime, rhythm.wakeUp), onEdit)
            InfoRow(R.string.rhythm_meals, rhythm.mealsText(), onEdit)
            InfoRow(R.string.rhythm_work, rhythm.workText(), onEdit)
        }
    }

@Composable
internal fun HealthSection(health: HealthInfo, onEdit: () -> Unit, onShowCard: () -> Unit) =
    CardSection(title = stringResource(R.string.emergency_title)) {
        Column {
            InfoRow(R.string.emergency_blood_type, health.bloodType?.text, onEdit)
            InfoRow(R.string.emergency_conditions, health.conditions, onEdit)
            InfoRow(R.string.emergency_allergies, health.allergies, onEdit)
            val contact = listOfNotNull(health.contactName, health.contactPhone).asList()
            InfoRow(R.string.emergency_contact, contact, onEdit)
        }
        if (health != HealthInfo()) {
            TextButton(onClick = onShowCard, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.emergency_show))
            }
        }
    }

private fun List<String>.asList(): String? = joinToString().ifEmpty { null }

@Composable
internal fun Note(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)
