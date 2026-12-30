package com.m2redx.whtandroid.presentation.food

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.domain.model.FoodEntry
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.domain.model.calorieTotal

/**
 * What was eaten on one day, meal by meal.
 *
 * @param lastMeal what it was the time before, offered while the meal is empty.
 */
@Composable
internal fun MealsCard(
    entries: List<FoodEntry>,
    onAddClick: (Meal) -> Unit,
    onEntryClick: (FoodEntry) -> Unit,
    modifier: Modifier = Modifier,
    lastMeal: (Meal) -> List<FoodEntry> = { emptyList() },
    onRepeatClick: (List<FoodEntry>) -> Unit = {},
) {
    CardSection(title = stringResource(R.string.food_meals), modifier = modifier) {
        val byMeal = entries.groupBy { it.meal }
        Meal.entries.forEachIndexed { index, meal ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val eaten = byMeal[meal].orEmpty()
            MealSection(meal, eaten, onAddClick = { onAddClick(meal) }, onEntryClick = onEntryClick)
            if (eaten.isEmpty()) {
                lastMeal(meal).takeIf { it.isNotEmpty() }?.let { last -> LastMealRow(last, onClick = { onRepeatClick(last) }) }
            }
        }
    }
}

/** Adds the same again with one tap. */
@Composable
private fun LastMealRow(entries: List<FoodEntry>, onClick: () -> Unit) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.small)
        .clickable(onClickLabel = stringResource(R.string.food_add), role = Role.Button, onClick = onClick)
        .heightIn(min = 48.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = stringResource(R.string.food_repeat),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = entries.joinToString { it.food.name },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    Text(
        text = caloriesText(entries.calorieTotal().calories),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun MealSection(
    meal: Meal,
    entries: List<FoodEntry>,
    onAddClick: () -> Unit,
    onEntryClick: (FoodEntry) -> Unit,
) {
    Column {
        val label = stringResource(meal.label)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = onAddClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.food_add_to, label),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        entries.forEach { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(
                        onClickLabel = stringResource(R.string.action_edit),
                        role = Role.Button,
                        onClick = { onEntryClick(entry) },
                    )
                    .heightIn(min = 52.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FoodSymbol(entry.food.name)
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = entry.food.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = amountText(entry),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = caloriesText(entry.calories),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
