package com.m2redx.whtandroid.presentation.widget

import android.content.Context
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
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
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.BrandColors
import com.m2redx.whtandroid.core.designsystem.theme.DarkBrandColors
import com.m2redx.whtandroid.core.designsystem.theme.DarkColors
import com.m2redx.whtandroid.core.designsystem.theme.LightBrandColors
import com.m2redx.whtandroid.core.designsystem.theme.LightColors
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.domain.model.EventOccurrence
import com.m2redx.whtandroid.domain.model.ThemePreference
import com.m2redx.whtandroid.domain.plan.DayAgenda
import com.m2redx.whtandroid.domain.plan.DayAgendaReader
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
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

/** The rest of today on the home screen, with ways to add something. */
class TodayWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(setOf(ShortSize, TallSize))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = entryPoint(context)
        val agendas = app.agendaReader.observe()
        val themes = app.settingsRepository.theme
        val firstAgenda = agendas.first()
        val firstTheme = themes.first()
        provideContent {
            // While this is still running, an update does not start it anew.
            val agenda by agendas.collectAsState(firstAgenda)
            val theme by themes.collectAsState(firstTheme)
            LaunchedEffect(agenda.changesAt) { app.updater.updateAt(agenda.changesAt) }
            TodayWidgetContent(agenda, widgetColors(theme), ZoneId.systemDefault())
        }
    }

    companion object {
        /** Room for the next plan only. */
        val ShortSize = DpSize(180.dp, 100.dp)
        val TallSize = DpSize(180.dp, 200.dp)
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
internal fun TodayWidgetContent(agenda: DayAgenda, colors: WidgetColors, zone: ZoneId) {
    val context = LocalContext.current
    val isTall = LocalSize.current.height >= TodayWidget.TallSize.height
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .shape(R.drawable.widget_background, colors.background)
            .padding(12.dp),
    ) {
        Header(agenda, colors)
        Spacer(GlanceModifier.height(8.dp))
        val first = agenda.next ?: agenda.others.firstOrNull()
        when {
            first == null -> Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity(WidgetLink.Today.toIntent(context))),
                contentAlignment = Alignment.Center,
            ) {
                val text = if (agenda.completable > 0) R.string.widget_all_done else R.string.widget_empty
                Text(text = context.getString(text), style = TextStyle(color = colors.muted, fontSize = 14.sp))
            }
            isTall -> {
                agenda.next?.let {
                    NextPlan(it, colors, zone)
                    Spacer(GlanceModifier.height(4.dp))
                }
                LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                    items(agenda.others) { PlanRow(it, colors, zone) }
                }
            }
            agenda.next != null -> NextPlan(agenda.next, colors, zone)
            else -> PlanRow(first, colors, zone)
        }
    }
}

@Composable
private fun Header(agenda: DayAgenda, colors: WidgetColors) {
    val context = LocalContext.current
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .padding(start = 4.dp)
                .clickable(actionStartActivity(WidgetLink.Today.toIntent(context))),
        ) {
            Text(
                text = agenda.date.toDayText(),
                style = TextStyle(color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            if (agenda.completable > 0) {
                Text(
                    text = context.getString(R.string.today_summary_progress, agenda.completed, agenda.completable),
                    style = TextStyle(color = colors.muted, fontSize = 12.sp),
                    maxLines = 1,
                )
            }
        }
        RoundButton(R.drawable.ic_edit, R.string.widget_type, colors.bubble, colors.onBubble, WidgetLink.Capture(isTyping = true))
        Spacer(GlanceModifier.width(4.dp))
        RoundButton(R.drawable.ic_mic, R.string.capture_open, colors.primary, colors.onPrimary, WidgetLink.Capture(isTyping = false))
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

private val TouchSize = 48.dp
private val EventIdKey = ActionParameters.Key<String>("eventId")
private val EpochDayKey = ActionParameters.Key<Long>("epochDay")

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
