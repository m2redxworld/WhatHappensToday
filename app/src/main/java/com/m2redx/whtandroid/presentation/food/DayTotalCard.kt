package com.m2redx.whtandroid.presentation.food

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.designsystem.theme.brandColors
import com.m2redx.whtandroid.domain.model.Food
import com.m2redx.whtandroid.domain.model.FoodEntry
import com.m2redx.whtandroid.domain.model.Macros
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.domain.model.calorieTotal
import com.m2redx.whtandroid.domain.model.macroTotal
import java.time.LocalDate

/** The calories of a day, and how they divide over carbohydrates, protein and fat. */
@Composable
internal fun DayTotalCard(entries: List<FoodEntry>, modifier: Modifier = Modifier) {
    val calories = entries.calorieTotal()
    val macros = entries.macroTotal()
    CardSection(title = stringResource(R.string.food_total), modifier = modifier) {
        Text(
            text = caloriesText(calories.calories),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        macros.shares?.let { shares ->
            val colors = MaterialTheme.brandColors.macros
            val parts = listOf(
                Part(R.string.food_carbs, macros.grams.carbs, shares.carbs, colors[0]),
                Part(R.string.food_protein, macros.grams.protein, shares.protein, colors[1]),
                Part(R.string.food_fat, macros.grams.fat, shares.fat, colors[2]),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Ring(parts)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    parts.forEach { PartRow(it) }
                }
            }
            Note(stringResource(R.string.food_shares_explained))
        }
        if (calories.unknown > 0) {
            Note(pluralStringResource(R.plurals.food_unknown_count, calories.unknown, calories.unknown))
        }
        if (macros.unknown > 0) {
            Note(pluralStringResource(R.plurals.food_macros_unknown_count, macros.unknown, macros.unknown))
        }
    }
}

private class Part(@param:StringRes val label: Int, val grams: Int, val percent: Int, val color: Color)

/** Clockwise from the top, in the order of the rows beside it, which say the same in words. */
@Composable
private fun Ring(parts: List<Part>) = Canvas(modifier = Modifier.size(112.dp)) {
    val width = 18.dp.toPx()
    val shown = parts.filter { it.percent > 0 }
    val gap = if (shown.size > 1) GAP_DEGREES else 0f
    var start = -90f
    shown.forEach { part ->
        val sweep = part.percent * 3.6f
        drawArc(
            color = part.color,
            startAngle = start + gap / 2,
            sweepAngle = (sweep - gap).coerceAtLeast(1f),
            useCenter = false,
            topLeft = Offset(width / 2, width / 2),
            size = Size(size.width - width, size.height - width),
            style = Stroke(width),
        )
        start += sweep
    }
}

@Composable
private fun PartRow(part: Part) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .semantics(mergeDescendants = true) {},
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(part.color),
    )
    Column(modifier = Modifier.weight(1f)) {
        Text(text = stringResource(part.label), style = MaterialTheme.typography.bodyMedium)
        Text(
            text = stringResource(R.string.food_grams, part.grams),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Text(text = stringResource(R.string.food_percent, part.percent), style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun Note(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

private const val GAP_DEGREES = 3f

@PreviewLightDark
@Composable
private fun DayTotalPreview() {
    val simit = Food("Simit", "1 adet (100 g)", 290, Macros(carbs = 56, protein = 9, fat = 4))
    WhtTheme {
        Surface {
            DayTotalCard(listOf(FoodEntry(1, LocalDate.of(2026, 12, 24), Meal.BREAKFAST, simit, halfPortions = 3)))
        }
    }
}
