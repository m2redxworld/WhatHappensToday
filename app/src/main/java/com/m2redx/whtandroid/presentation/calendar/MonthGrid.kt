package com.m2redx.whtandroid.presentation.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CappedFontScale
import com.m2redx.whtandroid.core.designsystem.theme.brandColors
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toShortDayName
import com.m2redx.whtandroid.domain.model.CycleDay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private val DayShape = RoundedCornerShape(16.dp)

/** More dashes than this do not fit, and the exact number is shown below the grid anyway. */
private const val MAX_DASHES = 3

/** Seven names share one row. */
private const val MAX_WEEKDAY_SCALE = 1.4f

/** The days of the month, each with a dash for every plan on it. */
@Composable
internal fun MonthGrid(uiState: CalendarUiState, onDateClick: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        // Every day already says its weekday to screen readers.
        CappedFontScale(MAX_WEEKDAY_SCALE) {
            Row(modifier = Modifier.clearAndSetSemantics {}) {
                DayOfWeek.entries.forEach { day ->
                    Text(
                        text = day.toShortDayName(),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
        uiState.month.toWeeks().forEach { week ->
            Row {
                week.forEach { date ->
                    if (date == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        Day(
                            date = date,
                            planCount = uiState.itemsOn(date).size,
                            cycleDay = uiState.cycleDays[date],
                            today = uiState.today,
                            isSelected = date == uiState.selectedDate,
                            onClick = { onDateClick(date) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        val shown = uiState.cycleDays.filterKeys { YearMonth.from(it) == uiState.month }.values.toSet()
        if (shown.isNotEmpty()) {
            FlowRow(
                modifier = Modifier
                    .padding(start = 7.dp, top = 6.dp)
                    // Every day already says it to screen readers.
                    .clearAndSetSemantics {},
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                shown.sorted().forEach {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CycleMark(it, MaterialTheme.colorScheme.tertiary)
                        Text(
                            text = stringResource(it.label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** Filled once it is certain, a ring while it is an estimate. */
@Composable
private fun CycleMark(day: CycleDay, color: Color) = Box(
    Modifier
        .size(7.dp)
        .then(if (day == CycleDay.ENTERED) Modifier.background(color, CircleShape) else Modifier.border(1.5.dp, color, CircleShape)),
)

private val CycleDay.label: Int
    get() = when (this) {
        CycleDay.ENTERED -> R.string.cycle_day_entered
        CycleDay.EXPECTED -> R.string.cycle_day_expected
    }

@Composable
private fun Day(
    date: LocalDate,
    planCount: Int,
    cycleDay: CycleDay?,
    today: LocalDate,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isToday = date == today
    val description = stringResource(
        if (isToday) R.string.calendar_today_description else R.string.calendar_day_description,
        date.toDayText(),
        planCount,
    ) + cycleDay?.let { ", " + stringResource(it.label) }.orEmpty()
    val background = when {
        isSelected -> Modifier.background(MaterialTheme.brandColors.accent)
        date < today -> Modifier
        else -> Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
    }
    // Keeps today recognisable while another day is selected.
    val border = if (isToday && !isSelected) {
        Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, DayShape)
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .padding(horizontal = 3.dp)
            .clip(DayShape)
            .then(background)
            .then(border)
            .selectable(selected = isSelected, onClick = onClick)
            .semantics { contentDescription = description }
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            modifier = Modifier.clearAndSetSemantics {},
            style = MaterialTheme.typography.titleSmall,
            color = when {
                isSelected -> Color.White
                date < today -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
        )
        if (cycleDay != null) CycleMark(cycleDay, if (isSelected) Color.White else MaterialTheme.colorScheme.tertiary)
        Row(
            // Takes up its space without plans too, so all numbers in a week are level.
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
        ) {
            val dashColor = if (isSelected) Color.White else MaterialTheme.colorScheme.primary
            repeat(planCount.coerceAtMost(MAX_DASHES)) {
                Box(
                    Modifier
                        .size(width = 7.dp, height = 3.dp)
                        .background(dashColor, CircleShape),
                )
            }
        }
    }
}
