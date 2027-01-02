package com.m2redx.whtandroid.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.domain.model.Meal
import com.m2redx.whtandroid.presentation.EventItem
import com.m2redx.whtandroid.presentation.EventMenuActions
import com.m2redx.whtandroid.presentation.calendar.CalendarRoute
import com.m2redx.whtandroid.presentation.food.FoodRoute
import com.m2redx.whtandroid.presentation.health.HealthRoute
import com.m2redx.whtandroid.presentation.today.TodayLinks
import com.m2redx.whtandroid.presentation.today.TodayPadding
import com.m2redx.whtandroid.presentation.today.TodayRoute
import java.time.LocalDate

/** From this width on, tabs move to the side so they do not take up scarce height in landscape. */
private val RailMinWidth = 600.dp

/**
 * The tabs and the microphone button.
 *
 * @param requestedDate a day to open on the first tab.
 * @param onCaptureClick gets the day on screen, or null for today, and whether to type instead of speak.
 */
@Composable
fun MainScreen(
    requestedDate: LocalDate?,
    onRequestedDateShown: () -> Unit,
    onCaptureClick: (LocalDate?, isTyping: Boolean) -> Unit,
    onEventClick: (EventItem) -> Unit,
    menuActions: EventMenuActions,
    onAddWorkoutClick: (LocalDate) -> Unit,
    onAddExerciseClick: (EventItem) -> Unit,
    onAddFoodClick: (LocalDate, Meal) -> Unit,
    onSearchClick: () -> Unit,
    onWeekClick: () -> Unit,
    onSuggestionsClick: () -> Unit,
    onSharedListClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val currentTab = navController.currentTab()
    var shownDate by remember { mutableStateOf<LocalDate?>(null) }
    LaunchedEffect(requestedDate) { if (requestedDate != null) navController.openTab(MainTab.TODAY) }
    val useRail = LocalWindowInfo.current.containerDpSize.width >= RailMinWidth

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
        bottomBar = {
            if (!useRail) {
                MainBottomBar(
                    currentTab = currentTab,
                    onTabClick = navController::openTab,
                    onCaptureClick = { onCaptureClick(shownDate, false) },
                    onTypeClick = { onCaptureClick(shownDate, true) },
                    hasGround = currentTab == MainTab.TODAY,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        // Lists scroll behind the floating bar, so they get the bottom space as padding of their own.
        val bottomPadding = innerPadding.calculateBottomPadding()
        // Today reaches up behind the status bar, the other tabs start below it.
        val topPadding = innerPadding.calculateTopPadding()
        val belowStatusBar = Modifier.padding(top = topPadding)
        val navigationBarHeight = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
        val layoutDirection = LocalLayoutDirection.current
        Row(
            modifier = Modifier
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                )
                .consumeWindowInsets(innerPadding),
        ) {
            if (useRail) {
                NavigationRail(
                    modifier = belowStatusBar.verticalScroll(rememberScrollState()),
                    containerColor = Color.Transparent,
                    header = {
                        CaptureButton(onClick = { onCaptureClick(shownDate, false) }, size = 64.dp)
                        TypeButton(onClick = { onCaptureClick(shownDate, true) }, modifier = Modifier.padding(top = 4.dp))
                    },
                ) {
                    MainTab.entries.forEach { tab ->
                        NavigationRailItem(
                            selected = tab == currentTab,
                            onClick = { navController.openTab(tab) },
                            icon = { TabIcon(tab) },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
            NavHost(
                navController = navController,
                startDestination = TodayTab,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                enterTransition = { fadeIn(tween(FADE_MILLIS)) },
                exitTransition = { fadeOut(tween(FADE_MILLIS)) },
            ) {
                composable<TodayTab> {
                    TodayRoute(
                        requestedDate = requestedDate,
                        onRequestedDateShown = onRequestedDateShown,
                        onEventClick = onEventClick,
                        menuActions = menuActions,
                        links = TodayLinks(
                            onAddClick = { onCaptureClick(shownDate, true) },
                            onWeekClick = onWeekClick,
                            onSuggestionsClick = onSuggestionsClick,
                            onSharedListClick = onSharedListClick,
                            onProfileClick = onProfileClick,
                            onSettingsClick = onSettingsClick,
                        ),
                        onDateShown = { shownDate = it },
                        snackbarHostState = snackbarHostState,
                        padding = TodayPadding(
                            top = topPadding,
                            bottom = bottomPadding,
                            ground = if (useRail) 0.dp else navigationBarHeight + BarSpace + 14.dp,
                        ),
                    )
                }
                composable<CalendarTab> {
                    CalendarRoute(
                        onSearchClick = onSearchClick,
                        onEventClick = onEventClick,
                        menuActions = menuActions,
                        onDateShown = { shownDate = it },
                        snackbarHostState = snackbarHostState,
                        bottomPadding = bottomPadding,
                        modifier = belowStatusBar,
                    )
                }
                composable<HealthTab> {
                    HealthRoute(
                        onEventClick = onEventClick,
                        onAddWorkoutClick = onAddWorkoutClick,
                        onAddExerciseClick = onAddExerciseClick,
                        onAddInfoClick = onProfileClick,
                        onDateShown = { shownDate = it },
                        snackbarHostState = snackbarHostState,
                        bottomPadding = bottomPadding,
                        modifier = belowStatusBar,
                    )
                }
                composable<FoodTab> {
                    FoodRoute(
                        onAddClick = onAddFoodClick,
                        onDateShown = { shownDate = it },
                        snackbarHostState = snackbarHostState,
                        bottomPadding = bottomPadding,
                        modifier = belowStatusBar,
                    )
                }
            }
        }
    }
}

@Composable
private fun NavHostController.currentTab(): MainTab {
    val entry by currentBackStackEntryAsState()
    return MainTab.entries.firstOrNull { entry?.destination?.hasRoute(it.route::class) == true } ?: MainTab.TODAY
}

/** Keeps Today as the only screen behind the other tabs, and each tab's scroll position and state. */
private fun NavHostController.openTab(tab: MainTab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
private fun TabIcon(tab: MainTab) {
    // The label next to it already names the tab.
    Icon(painter = painterResource(tab.icon), contentDescription = null)
}

internal const val FADE_MILLIS = 200
