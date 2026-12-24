package com.m2redx.whtandroid.presentation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.presentation.capture.CaptureRoute
import com.m2redx.whtandroid.presentation.eventform.EventFormRoute
import com.m2redx.whtandroid.presentation.food.FoodPickerRoute
import com.m2redx.whtandroid.presentation.navigation.CaptureRoute
import com.m2redx.whtandroid.presentation.navigation.EventFormRoute
import com.m2redx.whtandroid.presentation.navigation.FADE_MILLIS
import com.m2redx.whtandroid.presentation.navigation.FoodPickerRoute
import com.m2redx.whtandroid.presentation.navigation.MainRoute
import com.m2redx.whtandroid.presentation.navigation.MainScreen
import com.m2redx.whtandroid.presentation.navigation.SettingsRoute
import com.m2redx.whtandroid.presentation.navigation.ShoppingListRoute
import com.m2redx.whtandroid.presentation.navigation.WorkoutRoute
import com.m2redx.whtandroid.presentation.navigation.contentRoute
import com.m2redx.whtandroid.presentation.settings.SettingsRoute
import com.m2redx.whtandroid.presentation.shopping.ShoppingListRoute
import com.m2redx.whtandroid.presentation.workout.WorkoutRoute

/** Root of the UI: the tabbed main screen, and the screens that open on top of it. */
@Composable
fun WhtApp(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val workoutTitle = stringResource(R.string.event_category_workout)
    NavHost(
        navController = navController,
        startDestination = MainRoute,
        modifier = modifier.background(MaterialTheme.colorScheme.background),
        enterTransition = { fadeIn(tween(FADE_MILLIS)) },
        exitTransition = { fadeOut(tween(FADE_MILLIS)) },
    ) {
        composable<MainRoute> {
            MainScreen(
                onCaptureClick = { date ->
                    navController.navigate(CaptureRoute(date?.toEpochDay())) { launchSingleTop = true }
                },
                onEventClick = { item ->
                    if (item.meeting != null) {
                        context.openMeeting(item.meeting)
                    } else {
                        val route = item.event.contentRoute(item.scheduledDate) ?: EventFormRoute(eventId = item.event.id)
                        navController.navigate(route) { launchSingleTop = true }
                    }
                },
                onAddWorkoutClick = { date ->
                    navController.navigate(EventFormRoute(title = workoutTitle, epochDay = date.toEpochDay())) {
                        launchSingleTop = true
                    }
                },
                onAddFoodClick = { date, meal ->
                    navController.navigate(FoodPickerRoute(date.toEpochDay(), meal.name)) { launchSingleTop = true }
                },
                onSettingsClick = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
            )
        }
        composable<CaptureRoute> { entry ->
            val epochDay = entry.toRoute<CaptureRoute>().epochDay
            // Naming the route keeps a double tap from closing the main screen as well.
            CaptureRoute(
                onClose = { navController.popBackStack<CaptureRoute>(inclusive = true) },
                onConfirm = {
                    navController.navigate(EventFormRoute(title = it, epochDay = epochDay)) { launchSingleTop = true }
                },
            )
        }
        composable<EventFormRoute> { entry ->
            EventFormRoute(
                route = entry.toRoute(),
                onBack = { navController.popBackStack<EventFormRoute>(inclusive = true) },
                onFinished = { created ->
                    // Also closes the voice screen the text came from, or the screen the event was opened from.
                    navController.popBackStack<MainRoute>(inclusive = false)
                    created?.contentRoute(created.firstDate)?.let { navController.navigate(it) }
                },
            )
        }
        composable<ShoppingListRoute> { entry ->
            val route = entry.toRoute<ShoppingListRoute>()
            ShoppingListRoute(
                route = route,
                onBack = { navController.popBackStack<ShoppingListRoute>(inclusive = true) },
                onEditEvent = {
                    navController.navigate(EventFormRoute(eventId = route.eventId)) { launchSingleTop = true }
                },
            )
        }
        composable<WorkoutRoute> { entry ->
            val route = entry.toRoute<WorkoutRoute>()
            WorkoutRoute(
                route = route,
                onBack = { navController.popBackStack<WorkoutRoute>(inclusive = true) },
                onEditEvent = {
                    navController.navigate(EventFormRoute(eventId = route.eventId)) { launchSingleTop = true }
                },
            )
        }
        composable<FoodPickerRoute> { entry ->
            FoodPickerRoute(
                route = entry.toRoute(),
                onBack = { navController.popBackStack<FoodPickerRoute>(inclusive = true) },
            )
        }
        composable<SettingsRoute> {
            SettingsRoute(onBack = { navController.popBackStack<SettingsRoute>(inclusive = true) })
        }
    }
}
