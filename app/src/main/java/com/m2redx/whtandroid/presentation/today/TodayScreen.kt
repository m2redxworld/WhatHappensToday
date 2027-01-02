package com.m2redx.whtandroid.presentation.today

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.BarIcons
import com.m2redx.whtandroid.core.designsystem.component.CappedFontScale
import com.m2redx.whtandroid.core.designsystem.paper.AttentionPaper
import com.m2redx.whtandroid.core.designsystem.paper.LeftoverPaper
import com.m2redx.whtandroid.core.designsystem.paper.Paper
import com.m2redx.whtandroid.core.designsystem.paper.SecondAttentionPaper
import com.m2redx.whtandroid.core.designsystem.paper.SkyBackdrop
import com.m2redx.whtandroid.core.designsystem.paper.SkyColors
import com.m2redx.whtandroid.core.designsystem.paper.SkyTime
import com.m2redx.whtandroid.core.designsystem.paper.WaveHeight
import com.m2redx.whtandroid.core.designsystem.paper.colors
import com.m2redx.whtandroid.core.designsystem.paper.paperHill
import com.m2redx.whtandroid.core.designsystem.paper.skyTimeAt
import com.m2redx.whtandroid.core.designsystem.paper.sunHeight
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.designsystem.theme.brandColors
import com.m2redx.whtandroid.core.time.toDayText
import com.m2redx.whtandroid.core.time.toFullDateText
import com.m2redx.whtandroid.core.time.toTimeText
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.EventMenuActions
import com.m2redx.whtandroid.presentation.EventMenuBox
import com.m2redx.whtandroid.presentation.LoadedDays
import com.m2redx.whtandroid.presentation.ProfilePicture
import com.m2redx.whtandroid.presentation.dateOfPage
import com.m2redx.whtandroid.presentation.detailsText
import com.m2redx.whtandroid.presentation.openLabel
import com.m2redx.whtandroid.presentation.relativeDayText
import com.m2redx.whtandroid.presentation.rememberDayPagerState
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** Keeps lines readable on tablets and in landscape. */
private val MaxContentWidth = 640.dp

/** With more plans than this the landscape gets flatter, so that they all stay in sight. */
private const val MAX_TALL_HILLS = 3

/**
 * What lies over the landscape, which itself fills the whole screen.
 *
 * @property top height of the status bar.
 * @property bottom height of whatever floats over the end of the list.
 * @property ground how high the ground under the floating bar is; 0 without one.
 */
data class TodayPadding(val top: Dp = 0.dp, val bottom: Dp = 0.dp, val ground: Dp = 0.dp)

/** What can be opened from here, besides a plan. */
@Immutable
class TodayLinks(
    val onAddClick: () -> Unit = {},
    val onWeekClick: () -> Unit = {},
    val onSuggestionsClick: () -> Unit = {},
    val onSharedListClick: () -> Unit = {},
    val onProfileClick: () -> Unit = {},
    val onSettingsClick: () -> Unit = {},
)

/**
 * @param requestedDate a day to go to.
 * @param onDateShown called with the day on screen, or null for today.
 */
@Composable
fun TodayRoute(
    requestedDate: LocalDate?,
    onRequestedDateShown: () -> Unit,
    onEventClick: (EventItem) -> Unit,
    menuActions: EventMenuActions,
    links: TodayLinks,
    onDateShown: (LocalDate?) -> Unit,
    snackbarHostState: SnackbarHostState,
    padding: TodayPadding,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    uiState?.let { state ->
        LaunchedEffect(requestedDate) {
            requestedDate?.let {
                viewModel.selectDate(it)
                onRequestedDateShown()
            }
        }
        LaunchedEffect(state.selectedDate, state.today) {
            onDateShown(state.selectedDate.takeIf { it != state.today })
        }
        TodayScreen(
            uiState = state,
            onDateChange = viewModel::selectDate,
            onCompletedChange = viewModel::setCompleted,
            onUpdateFailureShown = viewModel::onUpdateFailureShown,
            onEventClick = onEventClick,
            menuActions = menuActions,
            links = links,
            snackbarHostState = snackbarHostState,
            padding = padding,
            modifier = modifier,
        )
    }
}

@Composable
fun TodayScreen(
    uiState: TodayUiState,
    onDateChange: (LocalDate) -> Unit,
    onCompletedChange: (EventItem, Boolean) -> Unit,
    onUpdateFailureShown: () -> Unit,
    onEventClick: (EventItem) -> Unit,
    menuActions: EventMenuActions,
    links: TodayLinks,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    padding: TodayPadding = TodayPadding(),
) {
    val updateFailedMessage = stringResource(R.string.timeline_update_failed)
    LaunchedEffect(uiState.updateFailed) {
        if (uiState.updateFailed) {
            snackbarHostState.showSnackbar(updateFailedMessage)
            onUpdateFailureShown()
        }
    }

    val skyTime = skyTimeAt(uiState.now, MaterialTheme.brandColors.isDark)
    val sky = skyTime.colors
    BarIcons(isStatusBarDark = skyTime == SkyTime.NIGHT, isNavigationBarDark = true)

    val selectedItems = uiState.days[uiState.selectedDate]
    val scene = when {
        selectedItems.isNullOrEmpty() -> SkyScene.EMPTY
        uiState.hillCountOn(uiState.selectedDate) <= MAX_TALL_HILLS -> SkyScene.TALL
        else -> SkyScene.FLAT
    }
    // The sun stands over the first hill of the day on screen, wherever its text lets that begin.
    var horizon by remember { mutableStateOf(300.dp) }
    val sunHeight = if (scene == SkyScene.EMPTY) (-40).dp else sunHeight(uiState.now, skyTime) * scene.sunScale
    val sunY = animateDpAsState(padding.top + horizon - sunHeight, label = "sun")
    val sunRadius by animateDpAsState(72.dp * scene.sunScale, label = "sun size")

    Box(modifier = modifier.fillMaxSize()) {
        SkyBackdrop(skyTime, { sunY.value }, sunRadius, Modifier.fillMaxSize())
        HorizontalPager(
            state = rememberDayPagerState(uiState.selectedDate, onDateChange),
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.top),
            key = { it },
        ) { page ->
            val date = dateOfPage(page)
            DayPage(
                uiState = uiState,
                date = date,
                sky = sky,
                onHorizonChange = { if (date == uiState.selectedDate) horizon = it },
                onTodayClick = { onDateChange(uiState.today) },
                onCompletedChange = onCompletedChange,
                onEventClick = onEventClick,
                menuActions = menuActions,
                links = links,
                bottomPadding = padding.bottom,
            )
        }
        // The list goes on behind it, so the floating bar stands on something calm.
        if (padding.ground > 0.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(padding.ground)
                    .paperHill(sky.ground.color, above = null, seed = 4, waveHeight = 12.dp),
            )
        }
    }
}

/** How much sky there is, which depends on how much is planned. */
private enum class SkyScene(val sunScale: Float) { EMPTY(1f), TALL(1f), FLAT(0.75f) }

private fun TodayUiState.hillCountOn(date: LocalDate): Int {
    val items = days[date].orEmpty()
    if (date != today) return items.size
    val sections = items.sectionsAt(now)
    return sections.missed.size + sections.open.size + undatedItems.size + leftovers.size.coerceAtMost(2)
}

/** One sheet of the landscape. Lists need to know its colour to draw the edge of the next one. */
private class Layer(val key: String, val paper: Paper, val content: @Composable (Modifier) -> Unit)

@Composable
private fun DayPage(
    uiState: TodayUiState,
    date: LocalDate,
    sky: SkyColors,
    onHorizonChange: (Dp) -> Unit,
    onTodayClick: () -> Unit,
    onCompletedChange: (EventItem, Boolean) -> Unit,
    onEventClick: (EventItem) -> Unit,
    menuActions: EventMenuActions,
    links: TodayLinks,
    bottomPadding: Dp,
) {
    val isToday = date == uiState.today
    val items = uiState.days[date]
    val next = uiState.nextItemOn(date)
    val isEmpty = items != null && items.isEmpty()
    val isTall = uiState.hillCountOn(date) <= MAX_TALL_HILLS
    val contentWidth = Modifier
        .widthIn(max = MaxContentWidth)
        .fillMaxWidth()
        .padding(horizontal = 24.dp)

    val layers = if (items == null) {
        emptyList()
    } else {
        val sections = if (isToday) items.sectionsAt(uiState.now) else DaySections(open = items)
        val undated = if (isToday) uiState.undatedItems else emptyList()
        val large = (next?.takeIf { it in sections.open } ?: sections.open.firstOrNull()).takeIf { isTall }

        fun plan(item: EventItem, paper: Paper, isMissed: Boolean = false) = Layer(item.key, paper) { modifier ->
            PlanOnHill(
                item = item,
                size = if (item == large) PlanSize.LARGE else if (isTall) PlanSize.MEDIUM else PlanSize.SMALL,
                paper = paper,
                today = uiState.today,
                onClick = { onEventClick(item) },
                onCompletedChange = { onCompletedChange(item, it) },
                menuActions = menuActions,
                modifier = modifier,
                isMissed = isMissed,
            )
        }

        buildList {
            if (isEmpty) {
                add(
                    Layer("empty", sky.hill(0, 2)) { modifier ->
                        EmptyActions(isToday, links, sky.hill(0, 2), modifier)
                    },
                )
            }
            if (sections.done.isNotEmpty()) {
                add(
                    Layer("done", sky.past) { modifier ->
                        DonePlans(sections.done, onEventClick, onCompletedChange, menuActions, uiState.today, modifier)
                    },
                )
            }
            if (isToday && uiState.leftovers.isNotEmpty()) {
                add(
                    Layer("leftovers", LeftoverPaper) { modifier ->
                        Leftovers(uiState.leftovers, uiState.today, onEventClick, onCompletedChange, menuActions, modifier)
                    },
                )
            }
            sections.missed.forEachIndexed { index, item ->
                add(plan(item, if (index % 2 == 0) AttentionPaper else SecondAttentionPaper, isMissed = true))
            }
            val hillCount = sections.open.size + undated.size
            sections.open.forEachIndexed { index, item -> add(plan(item, sky.hill(index, hillCount))) }
            undated.forEachIndexed { index, item ->
                val layer = plan(item, sky.hill(sections.open.size + index, hillCount))
                add(if (index > 0) layer else layer.titled(R.string.today_undated_title))
            }
            val tomorrow = uiState.today.plusDays(1)
            val firstTomorrow = uiState.days[tomorrow]?.firstOrNull { !it.isCompleted }
            if (isToday && isEmpty && firstTomorrow != null) {
                add(
                    Layer("tomorrow", sky.hill(1, 2)) { modifier ->
                        TomorrowFirst(firstTomorrow, onClick = { onEventClick(firstTomorrow) }, modifier)
                    },
                )
            }
            if (isToday) {
                add(Layer("links", sky.ground) { modifier -> DayLinks(links, uiState.hasSharedList, modifier) })
            }
        }
    }

    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val windowHeight = LocalWindowInfo.current.containerDpSize.height
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                // The last sheet goes on to the bottom of the screen.
                val last = listState.layoutInfo.visibleItemsInfo.lastOrNull() ?: return@drawBehind
                val paper = layers.lastOrNull()?.paper
                if (paper != null && last.index == listState.layoutInfo.totalItemsCount - 1) {
                    // Overlaps by a pixel, so the sky does not shine through.
                    drawRect(paper.color, topLeft = Offset(0f, last.offset + last.size - 1f))
                }
            },
        contentPadding = PaddingValues(bottom = bottomPadding),
    ) {
        item(key = "header") {
            CompositionLocalProvider(LocalContentColor provides sky.sky.content) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { onHorizonChange(with(density) { it.height.toDp() }) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    DayHeader(uiState, date, items, next, sky.sky, onTodayClick, links, isNarrow = !isTall, contentWidth)
                    val skyGap = when {
                        isEmpty -> 0.dp
                        isTall -> (windowHeight * 0.17f).coerceIn(32.dp, 150.dp)
                        else -> 24.dp
                    }
                    Spacer(modifier = Modifier.height(skyGap))
                }
            }
        }
        if (isEmpty) item(key = "scene") { EmptyScene(sky.hill(0, 2).color) }
        itemsIndexed(layers, key = { _, layer -> layer.key }) { index, layer ->
            CompositionLocalProvider(LocalContentColor provides layer.paper.content) {
                Box(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .then(
                            if (index == 0 && isEmpty) {
                                Modifier.background(layer.paper.color)
                            } else {
                                Modifier.paperHill(
                                    color = layer.paper.color,
                                    above = layers.getOrNull(index - 1)?.paper?.color,
                                    seed = index,
                                    waveHeight = if (index == 0) 30.dp else WaveHeight,
                                )
                            },
                        ),
                    contentAlignment = Alignment.TopCenter,
                ) { layer.content(contentWidth) }
            }
        }
    }
}

private fun Layer.titled(@StringRes title: Int) = Layer(key, paper) { modifier ->
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(title),
            modifier = modifier
                .padding(vertical = 6.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        content(modifier)
    }
}

@Composable
private fun DayHeader(
    uiState: TodayUiState,
    date: LocalDate,
    items: List<EventItem>?,
    next: EventItem?,
    paper: Paper,
    onTodayClick: () -> Unit,
    links: TodayLinks,
    isNarrow: Boolean,
    modifier: Modifier = Modifier,
) {
    val today = uiState.today
    val isToday = date == today
    Column(modifier = modifier.padding(top = 8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                val name = uiState.profile?.run { firstName ?: name }
                if (isToday && name != null) {
                    Text(
                        text = stringResource(R.string.today_greeting_name, name),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val dayText = if (date.year == today.year) date.toDayText() else date.toFullDateText()
                Text(
                    text = dayText,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            HeaderButton(R.drawable.ic_settings, stringResource(R.string.nav_settings), paper, links.onSettingsClick)
            val profileLabel = stringResource(R.string.profile_title)
            if (uiState.profile?.photoPath == null) {
                HeaderButton(R.drawable.ic_person, profileLabel, paper, links.onProfileClick)
            } else {
                ProfilePicture(
                    photoPath = uiState.profile.photoPath,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = links.onProfileClick)
                        .semantics { contentDescription = profileLabel },
                )
            }
        }
        val (big, small) = headline(uiState, date, items, next)
        Column(
            modifier = Modifier
                .padding(top = 14.dp, end = if (isNarrow) 110.dp else 0.dp)
                // One sentence, set in two sizes.
                .semantics(mergeDescendants = true) { heading() },
        ) {
            val bigSize = if (isNarrow) 62.sp else 88.sp
            // Large as it is, it need not grow with the letters of the device.
            CappedFontScale(1.15f) {
                Text(
                    text = big,
                    style = MaterialTheme.typography.displayLarge.copy(lineHeight = bigSize),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 30.sp, maxFontSize = bigSize, stepSize = 2.sp),
                )
            }
            if (small != null) {
                val smallSize = if (isNarrow) 26.sp else 34.sp
                Text(
                    text = small,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = smallSize, lineHeight = smallSize * 1.1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!isToday) {
            PaperButton(
                text = stringResource(R.string.today_return),
                paper = paper,
                onClick = onTodayClick,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

/** What matters most about the day, and the rest of the sentence. */
@Composable
private fun headline(uiState: TodayUiState, date: LocalDate, items: List<EventItem>?, next: EventItem?): Pair<String, String?> {
    val isToday = date == uiState.today
    val start = next?.startTime
    return when {
        !isToday -> relativeDayText(date, uiState.today) to items?.let {
            if (it.isEmpty()) stringResource(R.string.today_no_plans) else stringResource(R.string.calendar_plan_count, it.size)
        }
        items == null -> stringResource(R.string.nav_today) to null
        items.isEmpty() -> stringResource(R.string.today_empty) to stringResource(R.string.today_empty_body)
        next != null && start != null ->
            timeUntilText(uiState.now, start) to stringResource(R.string.today_next, next.event.title)
        items.all { it.isCompleted || !it.event.type.isCompletable } && items.any { it.isCompleted } ->
            stringResource(R.string.today_all_done) to stringResource(R.string.today_all_done_body)
        else -> stringResource(R.string.today_calm) to stringResource(R.string.today_calm_body)
    }
}

@Composable
private fun timeUntilText(now: LocalTime, start: LocalTime): String {
    val minutes = ChronoUnit.MINUTES.between(now.truncatedTo(ChronoUnit.MINUTES), start).toInt()
    return when {
        minutes < 60 -> stringResource(R.string.duration_minutes, minutes)
        minutes % 60 == 0 -> stringResource(R.string.duration_hours, minutes / 60)
        else -> stringResource(R.string.duration_hours_minutes, minutes / 60, minutes % 60)
    }
}

@Composable
private fun HeaderButton(@DrawableRes icon: Int, label: String, paper: Paper, onClick: () -> Unit) = FilledIconButton(
    onClick = onClick,
    modifier = Modifier.size(48.dp),
    colors = IconButtonDefaults.filledIconButtonColors(containerColor = paper.content, contentColor = paper.color),
) { Icon(painterResource(icon), contentDescription = label) }

/** What is behind, in one line until somebody wants to see it. */
@Composable
private fun DonePlans(
    items: List<EventItem>,
    onEventClick: (EventItem) -> Unit,
    onCompletedChange: (EventItem, Boolean) -> Unit,
    menuActions: EventMenuActions,
    today: LocalDate,
    modifier: Modifier = Modifier,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.animateContentSize()) {
        val state = stringResource(if (isExpanded) R.string.today_expanded else R.string.today_collapsed)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button) { isExpanded = !isExpanded }
                .semantics { stateDescription = state }
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(22.dp))
            Text(
                text = stringResource(R.string.today_done_count, items.size),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
            )
            Icon(
                painter = painterResource(R.drawable.ic_next),
                contentDescription = null,
                modifier = Modifier.rotate(if (isExpanded) 270f else 90f),
            )
        }
        if (isExpanded) {
            items.forEach { item ->
                key(item.key) {
                    DoneRow(item, today, { onEventClick(item) }, { onCompletedChange(item, it) }, menuActions)
                }
            }
        }
    }
}

@Composable
private fun DoneRow(
    item: EventItem,
    today: LocalDate,
    onClick: () -> Unit,
    onCompletedChange: (Boolean) -> Unit,
    menuActions: EventMenuActions,
) {
    Row(modifier = Modifier.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        EventMenuBox(item, today, menuActions, Modifier.weight(1f)) { openMenu ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .combinedClickable(
                        onClickLabel = stringResource(item.openLabel),
                        onLongClickLabel = openMenu?.let { stringResource(R.string.event_menu) },
                        onLongClick = openMenu,
                        onClick = onClick,
                    )
                    .padding(vertical = 6.dp),
            ) {
                Text(
                    text = item.event.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val time = if (item.event.isAllDay) stringResource(R.string.event_all_day) else item.startTime?.toTimeText()
                val details = listOfNotNull(time, detailsText(item, today).ifEmpty { null })
                if (details.isNotEmpty()) {
                    Text(
                        text = details.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (item.event.type.isCompletable) PaperToggle(item.event.title, item.isCompleted, onCompletedChange)
    }
}

@Composable
private fun DayLinks(links: TodayLinks, hasSharedList: Boolean, modifier: Modifier = Modifier) =
    FlowRow(modifier = modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        DayLink(stringResource(R.string.suggestions_title), links.onSuggestionsClick)
        DayLink(stringResource(R.string.week_title), links.onWeekClick)
        if (hasSharedList) DayLink(stringResource(R.string.shared_title), links.onSharedListClick)
    }

@Composable
private fun DayLink(text: String, onClick: () -> Unit) =
    TextButton(onClick = onClick, colors = paperTextButtonColors(), contentPadding = PaddingValues(vertical = 8.dp)) {
        Text(text)
        Icon(painterResource(R.drawable.ic_next), contentDescription = null)
    }

@PreviewLightDark
@Composable
private fun EmptyTodayPreview() {
    val today = LocalDate.of(2026, 12, 22)
    WhtTheme {
        TodayScreen(
            uiState = TodayUiState(today, LocalTime.NOON, days = LoadedDays(today, today, emptyMap())),
            onDateChange = {},
            onCompletedChange = { _, _ -> },
            onUpdateFailureShown = {},
            onEventClick = {},
            menuActions = EventMenuActions(),
            links = TodayLinks(),
            snackbarHostState = remember { SnackbarHostState() },
        )
    }
}
