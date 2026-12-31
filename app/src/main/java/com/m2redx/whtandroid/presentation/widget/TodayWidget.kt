package com.m2redx.whtandroid.presentation.widget

import android.content.Context
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.BrandColors
import com.m2redx.whtandroid.core.designsystem.theme.DarkBrandColors
import com.m2redx.whtandroid.core.designsystem.theme.DarkColors
import com.m2redx.whtandroid.core.designsystem.theme.LightBrandColors
import com.m2redx.whtandroid.core.designsystem.theme.LightColors
import com.m2redx.whtandroid.core.time.toDayName
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toShortDateText
import com.m2redx.whtandroid.core.time.toShortDayName
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.ThemePreference
import com.m2redx.whtandroid.domain.plan.DayAgenda
import com.m2redx.whtandroid.domain.plan.DayAgendaReader
import com.m2redx.whtandroid.domain.plan.MonthAgenda
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

/** Glance creates its classes itself, so they have to ask for what they need. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    val agendaReader: DayAgendaReader
    val settingsRepository: SettingsRepository
    val eventRepository: EventRepository
    val updater: WidgetUpdater
}

private fun entryPoint(context: Context) =
    EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)

/** The month and what is left of one of its days on the home screen, with ways to add something. */
class TodayWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(setOf(ShortSize, TallSize, MonthSize, NarrowMonthSize, WideMonthSize))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = entryPoint(context)
        val agendas = app.agendaReader.observe()
        val themes = app.settingsRepository.theme
        val firstMonth = agendas.first()
        val firstTheme = themes.first()
        provideContent {
            // While this is still running, an update does not start it anew.
            val month by agendas.collectAsState(firstMonth)
            val theme by themes.collectAsState(firstTheme)
            val changesAt = month.changesAt
            LaunchedEffect(changesAt) { app.updater.updateAt(changesAt) }
            TodayWidgetContent(month, currentState<Preferences>().selectedDay(month.today), widgetColors(theme), ZoneId.systemDefault())
        }
    }

    companion object {
        /** Room for the next plan only. */
        val ShortSize = DpSize(180.dp, 100.dp)
        val TallSize = DpSize(180.dp, 200.dp)

        /** The month above the plan of the day. */
        val MonthSize = DpSize(230.dp, 330.dp)

        /** Too low for that, so they are next to each other. */
        val NarrowMonthSize = DpSize(320.dp, 195.dp)

        /** The same with more room, such as on a phone that is held sideways. */
        val WideMonthSize = DpSize(420.dp, 180.dp)
    }
}

internal data class WidgetColors(
    val background: ColorProvider,
    val card: ColorProvider,
    val text: ColorProvider,
    val muted: ColorProvider,
    val primary: ColorProvider,
    val onPrimary: ColorProvider,
    val outline: ColorProvider,
    val bubble: ColorProvider,
    val onBubble: ColorProvider,
)

/** Follows the theme chosen in the app, which can differ from the one of the phone. */
internal fun widgetColors(theme: ThemePreference): WidgetColors {
    fun pick(light: Color, dark: Color) = when (theme) {
        ThemePreference.SYSTEM -> androidx.glance.color.ColorProvider(day = light, night = dark)
        ThemePreference.LIGHT -> ColorProvider(light)
        ThemePreference.DARK -> ColorProvider(dark)
    }
    fun brand(color: BrandColors.() -> Color) = pick(LightBrandColors.color(), DarkBrandColors.color())
    return WidgetColors(
        background = pick(LightColors.background, DarkColors.background),
        card = brand { summaryCard },
        text = pick(LightColors.onSurface, DarkColors.onSurface),
        muted = pick(LightColors.onSurfaceVariant, DarkColors.onSurfaceVariant),
        primary = pick(LightColors.primary, DarkColors.primary),
        onPrimary = pick(LightColors.onPrimary, DarkColors.onPrimary),
        outline = pick(LightColors.outline, DarkColors.outline),
        bubble = brand { bubble },
        onBubble = brand { onBubble },
    )
}

@Composable
internal fun TodayWidgetContent(month: MonthAgenda, selectedDay: LocalDate, colors: WidgetColors, zone: ZoneId) {
    val size = LocalSize.current
    val isNarrow = size == TodayWidget.NarrowMonthSize
    val isBeside = isNarrow || size == TodayWidget.WideMonthSize
    val hasMonth = isBeside || size == TodayWidget.MonthSize
    // Without the calendar there would be no way back to today.
    val agenda = month.days[selectedDay].takeIf { hasMonth } ?: month.days.getValue(month.today)
    val isToday = agenda.date == month.today
    val background = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .shape(R.drawable.widget_background, colors.background)
        .padding(WidgetPadding)
    if (isBeside) {
        Row(modifier = background) {
            val room = size.height - WidgetPadding * 2 - WeekdayHeight
            MonthGrid(month, agenda.date, colors, minOf(DayHeight, room / month.weeks.size), GlanceModifier.width(if (isNarrow) 154.dp else 200.dp))
            Spacer(GlanceModifier.width(if (isNarrow) 4.dp else 12.dp))
            Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
                Header(agenda, isToday, isNarrow, colors)
                Spacer(GlanceModifier.height(8.dp))
                Plans(agenda, isToday, isList = true, colors, zone)
            }
        }
    } else {
        Column(modifier = background) {
            Header(agenda, isToday, isNarrow = false, colors)
            Spacer(GlanceModifier.height(8.dp))
            if (hasMonth) {
                MonthGrid(month, agenda.date, colors, DayHeight, GlanceModifier.fillMaxWidth())
                Spacer(GlanceModifier.height(8.dp))
            }
            Plans(agenda, isToday, isList = size.height >= TodayWidget.TallSize.height, colors, zone)
        }
    }
}

/** The days of the month, with a dot below those that have more than the plans of every day. A touch shows that day in the widget. */
@Composable
private fun MonthGrid(month: MonthAgenda, selectedDay: LocalDate, colors: WidgetColors, dayHeight: Dp, modifier: GlanceModifier) {
    Column(modifier = modifier) {
        Row(modifier = GlanceModifier.fillMaxWidth().height(WeekdayHeight)) {
            DayOfWeek.entries.forEach {
                Text(
                    text = it.toShortDayName(),
                    modifier = GlanceModifier.defaultWeight(),
                    style = TextStyle(color = colors.muted, fontSize = cappedSp(10f), textAlign = TextAlign.Center),
                    maxLines = 1,
                )
            }
        }
        month.weeks.forEach { week ->
            Row(modifier = GlanceModifier.fillMaxWidth().height(dayHeight)) {
                week.forEach { Day(it, month.today, isSelected = it.date == selectedDay, colors, dayHeight) }
            }
        }
    }
}

@Composable
private fun RowScope.Day(day: DayAgenda, today: LocalDate, isSelected: Boolean, colors: WidgetColors, height: Dp) {
    val context = LocalContext.current
    val isToday = day.date == today
    val label = if (isToday) R.string.calendar_today_description else R.string.calendar_day_description
    val description = context.getString(label, day.date.toDayText(), day.count)
    val color = when {
        isSelected -> colors.onPrimary
        isToday -> colors.primary
        day.date.month != today.month -> colors.outline
        else -> colors.text
    }
    Box(
        modifier = GlanceModifier
            .defaultWeight()
            .height(height)
            .clickable(actionRunCallback<SelectDayAction>(actionParametersOf(EpochDayKey to day.date.toEpochDay())))
            .semantics { contentDescription = if (isSelected) context.getString(R.string.widget_day_selected, description) else description },
        contentAlignment = Alignment.Center,
    ) {
        // A seventh of the narrow calendar is all it can have there.
        val isNarrow = LocalSize.current == TodayWidget.NarrowMonthSize
        val circle = GlanceModifier.size(minOf(height, if (isNarrow) 22.dp else 27.dp))
        Column(
            modifier = if (isSelected) circle.shape(R.drawable.widget_circle, colors.primary) else circle,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = day.date.dayOfMonth.toString(),
                style = TextStyle(
                    color = color,
                    fontSize = cappedSp(12f),
                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                ),
                maxLines = 1,
            )
            // Takes up its space without plans too, so all numbers in a week are level.
            val dot = GlanceModifier.size(3.dp)
            Box(modifier = if (day.isSpecial) dot.shape(R.drawable.widget_circle, if (isSelected) color else colors.primary) else dot) {}
        }
    }
}

/** The days have a fixed size, so their text can only grow a little with the font of the phone. */
@Composable
private fun cappedSp(size: Float): TextUnit {
    val scale = LocalContext.current.resources.configuration.fontScale
    return (size * minOf(scale, MAX_DAY_SCALE) / scale).sp
}

/** @param isList whether there is room for more than one. */
@Composable
private fun Plans(agenda: DayAgenda, isToday: Boolean, isList: Boolean, colors: WidgetColors, zone: ZoneId) {
    val context = LocalContext.current
    Box(modifier = GlanceModifier.fillMaxSize()) {
        val first = agenda.next ?: agenda.others.firstOrNull()
        when {
            first == null -> Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity(WidgetLink.Today.toIntent(context))),
                contentAlignment = Alignment.Center,
            ) {
                val text = when {
                    agenda.completable > 0 -> if (isToday) R.string.widget_all_done else R.string.widget_day_done
                    else -> if (isToday) R.string.widget_empty else R.string.widget_day_empty
                }
                Text(text = context.getString(text), style = TextStyle(color = colors.muted, fontSize = 14.sp))
            }
            isList -> LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                // Scrolls along, because below the calendar there is not much room.
                agenda.next?.let { next ->
                    item {
                        Box(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 4.dp)) { NextPlan(next, colors, zone) }
                    }
                }
                items(agenda.others) { PlanRow(it, colors, zone) }
            }
            agenda.next != null -> NextPlan(agenda.next, colors, zone)
            else -> PlanRow(first, colors, zone)
        }
    }
}

/** @param isNarrow leaves room for little more than the date. */
@Composable
private fun Header(agenda: DayAgenda, isToday: Boolean, isNarrow: Boolean, colors: WidgetColors) {
    val context = LocalContext.current
    val day = agenda.date.takeIf { !isToday }
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .padding(start = 4.dp)
                .clickable(actionStartActivity(WidgetLink.Today.toIntent(context))),
        ) {
            Text(
                text = if (isNarrow) agenda.date.toShortDateText() else agenda.date.toDayText(),
                style = TextStyle(color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            val detail = when {
                isNarrow -> agenda.date.dayOfWeek.toDayName()
                agenda.completable > 0 ->
                    context.getString(R.string.today_summary_progress, agenda.completed, agenda.completable)
                else -> null
            }
            if (detail != null) {
                Text(
                    text = detail,
                    style = TextStyle(color = colors.muted, fontSize = 12.sp),
                    maxLines = 1,
                )
            }
        }
        RoundButton(R.drawable.ic_edit, R.string.widget_type, colors.bubble, colors.onBubble, WidgetLink.Capture(isTyping = true, day))
        Spacer(GlanceModifier.width(4.dp))
        RoundButton(R.drawable.ic_mic, R.string.capture_open, colors.primary, colors.onPrimary, WidgetLink.Capture(isTyping = false, day))
    }
}

@Composable
private fun RoundButton(@DrawableRes icon: Int, label: Int, color: ColorProvider, onColor: ColorProvider, link: WidgetLink) {
    val context = LocalContext.current
    // Looks smaller than the area that can be touched.
    Box(
        modifier = GlanceModifier
            .size(TouchSize)
            .clickable(actionStartActivity(link.toIntent(context)))
            .semantics { contentDescription = context.getString(label) },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = GlanceModifier
                .size(40.dp)
                .shape(R.drawable.widget_circle, color),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, onColor, 20.dp)
        }
    }
}

@Composable
private fun NextPlan(occurrence: EventOccurrence, colors: WidgetColors, zone: ZoneId) {
    val context = LocalContext.current
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .shape(R.drawable.widget_card, colors.card)
            .padding(start = 14.dp, top = 6.dp, end = 4.dp, bottom = 6.dp)
            .clickable(actionStartActivity(occurrence.link.toIntent(context))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = context.getString(R.string.today_summary_next, occurrence.timeText(context, zone)),
                style = TextStyle(color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
            Text(
                text = occurrence.event.title,
                style = TextStyle(color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
        CompleteButton(occurrence, colors)
    }
}

@Composable
private fun PlanRow(occurrence: EventOccurrence, colors: WidgetColors, zone: ZoneId) {
    val context = LocalContext.current
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 4.dp)
            .clickable(actionStartActivity(occurrence.link.toIntent(context))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Above each other, so that both have room with a large font.
        Column(modifier = GlanceModifier.defaultWeight().padding(vertical = 5.dp)) {
            Text(
                text = occurrence.timeText(context, zone),
                style = TextStyle(color = colors.muted, fontSize = 12.sp),
                maxLines = 1,
            )
            Text(
                text = occurrence.event.title,
                style = TextStyle(color = colors.text, fontSize = 14.sp),
                maxLines = 1,
            )
        }
        CompleteButton(occurrence, colors)
    }
}

/** Nothing for events that simply pass, such as meetings. */
@Composable
private fun CompleteButton(occurrence: EventOccurrence, colors: WidgetColors) {
    if (!occurrence.event.type.isCompletable) return
    val context = LocalContext.current
    Box(
        modifier = GlanceModifier
            .size(TouchSize)
            .clickable(
                actionRunCallback<CompleteAction>(
                    actionParametersOf(EventIdKey to occurrence.event.id, EpochDayKey to occurrence.scheduledDate.toEpochDay()),
                ),
            )
            .semantics { contentDescription = context.getString(R.string.widget_complete, occurrence.event.title) },
        contentAlignment = Alignment.Center,
    ) {
        Icon(R.drawable.widget_ring, colors.outline, 24.dp)
    }
}

@Composable
private fun Icon(@DrawableRes icon: Int, color: ColorProvider, size: Dp) = Image(
    provider = ImageProvider(icon),
    contentDescription = null,
    modifier = GlanceModifier.size(size),
    colorFilter = ColorFilter.tint(color),
)

/** Rounded corners as a picture, because the system only rounds them itself from Android 12 on. */
private fun GlanceModifier.shape(@DrawableRes shape: Int, color: ColorProvider) =
    background(ImageProvider(shape), ContentScale.FillBounds, ColorFilter.tint(color))

/** Meetings can only be opened in the calendar of the phone, which the app does from its own list. */
private val EventOccurrence.link: WidgetLink
    get() = if (meeting != null) WidgetLink.Today else WidgetLink.Plan(event.id, scheduledDate)

private fun EventOccurrence.timeText(context: Context, zone: ZoneId): String =
    startAt?.atZone(zone)?.toLocalTime()?.toTimeText() ?: context.getString(R.string.event_all_day)

/**
 * The day that was touched. Forgotten once the day is over on which that happened, so that the widget starts each day with
 * today.
 */
private fun Preferences.selectedDay(today: LocalDate): LocalDate =
    this[SelectedDayKey]?.takeIf { this[SelectedOnKey] == today.toEpochDay() }?.let(LocalDate::ofEpochDay) ?: today

private val TouchSize = 48.dp
private val WidgetPadding = 12.dp
private val WeekdayHeight = 16.dp
private val DayHeight = 28.dp
private const val MAX_DAY_SCALE = 1.1f
private val SelectedDayKey = longPreferencesKey("selected_day")
private val SelectedOnKey = longPreferencesKey("selected_on")
private val EventIdKey = ActionParameters.Key<String>("eventId")
private val EpochDayKey = ActionParameters.Key<Long>("epochDay")

class SelectDayAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val day = parameters[EpochDayKey] ?: return
        updateAppWidgetState(context, glanceId) {
            it[SelectedDayKey] = day
            it[SelectedOnKey] = LocalDate.now().toEpochDay()
        }
        TodayWidget().update(context, glanceId)
    }
}

class CompleteAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val eventId = parameters[EventIdKey] ?: return
        val date = LocalDate.ofEpochDay(parameters[EpochDayKey] ?: return)
        try {
            val events = entryPoint(context).eventRepository
            // Null if it has been deleted since; the update below then takes it off the widget.
            events.getEvent(eventId)?.let { events.setCompleted(it, date, isCompleted = true) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // It stays on the widget, which shows that it is still open.
            Log.e("CompleteAction", "Could not complete the plan", e)
        }
        TodayWidget().update(context, glanceId)
    }
}
