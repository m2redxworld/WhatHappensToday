package com.m2redx.whtandroid.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.presentation.today.TodayRoute

/** From this width on, tabs move to the side so they do not take up scarce height in landscape. */
private val RailMinWidth = 600.dp

/** The three tabs and the microphone button. */
@Composable
fun MainScreen(onCaptureClick: () -> Unit, modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val currentTab = navController.currentTab()
    val useRail = LocalWindowInfo.current.containerDpSize.width >= RailMinWidth

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            if (!useRail) {
                NavigationBar {
                    MainTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == currentTab,
                            onClick = { navController.openTab(tab) },
                            icon = { TabIcon(tab) },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (!useRail && currentTab != MainTab.SETTINGS) CaptureButton(onCaptureClick, size = 76.dp)
        },
        floatingActionButtonPosition = FabPosition.Center,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            if (useRail) {
                NavigationRail(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    containerColor = MaterialTheme.colorScheme.background,
                    header = { CaptureButton(onCaptureClick, size = 64.dp) },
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
                composable<TodayTab> { TodayRoute(snackbarHostState = snackbarHostState) }
                composable<CalendarTab> { InProgressScreen(title = stringResource(R.string.nav_calendar)) }
                composable<SettingsTab> { InProgressScreen(title = stringResource(R.string.nav_settings)) }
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

@Composable
private fun CaptureButton(onClick: () -> Unit, size: Dp) {
    FloatingActionButton(
        onClick = onClick,
        modifier = Modifier.size(size),
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_mic),
            contentDescription = stringResource(R.string.capture_open),
            modifier = Modifier.size(size * 0.45f),
        )
    }
}

internal const val FADE_MILLIS = 200
