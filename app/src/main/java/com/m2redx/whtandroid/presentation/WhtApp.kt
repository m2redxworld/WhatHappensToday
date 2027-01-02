package com.m2redx.whtandroid.presentation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.domain.model.dayFor
import com.m2redx.whtandroid.presentation.capture.CaptureRoute
import com.m2redx.whtandroid.presentation.cycle.CycleRoute
import com.m2redx.whtandroid.presentation.eventform.EventFormOutcome
import com.m2redx.whtandroid.presentation.eventform.EventFormRoute
import com.m2redx.whtandroid.presentation.food.FoodPickerRoute
import com.m2redx.whtandroid.presentation.habit.HabitRoute
import com.m2redx.whtandroid.presentation.intro.IntroScreen
import com.m2redx.whtandroid.presentation.medicine.MedicineRoute
import com.m2redx.whtandroid.presentation.navigation.CaptureRoute
import com.m2redx.whtandroid.presentation.navigation.CycleRoute
import com.m2redx.whtandroid.presentation.navigation.EmergencyCardRoute
import com.m2redx.whtandroid.presentation.navigation.EventFormRoute
import com.m2redx.whtandroid.presentation.navigation.FADE_MILLIS
import com.m2redx.whtandroid.presentation.navigation.FoodPickerRoute
import com.m2redx.whtandroid.presentation.navigation.HabitRoute
import com.m2redx.whtandroid.presentation.navigation.IntroRoute
import com.m2redx.whtandroid.presentation.navigation.MainRoute
import com.m2redx.whtandroid.presentation.navigation.MainScreen
import com.m2redx.whtandroid.presentation.navigation.MedicineRoute
import com.m2redx.whtandroid.presentation.navigation.PetRoute
import com.m2redx.whtandroid.presentation.navigation.ProfileRoute
import com.m2redx.whtandroid.presentation.navigation.RhythmRoute
import com.m2redx.whtandroid.presentation.navigation.SearchRoute
import com.m2redx.whtandroid.presentation.navigation.SettingsRoute
import com.m2redx.whtandroid.presentation.navigation.SharedListRoute
import com.m2redx.whtandroid.presentation.navigation.ShoppingListRoute
import com.m2redx.whtandroid.presentation.navigation.SuggestionRoute
import com.m2redx.whtandroid.presentation.navigation.WeekRoute
import com.m2redx.whtandroid.presentation.navigation.WorkoutRoute
import com.m2redx.whtandroid.presentation.navigation.contentRoute
import com.m2redx.whtandroid.presentation.notice.Notice
import com.m2redx.whtandroid.presentation.notice.NoticeHost
import com.m2redx.whtandroid.presentation.notice.NoticeViewModel
import com.m2redx.whtandroid.presentation.pet.PetRoute
import com.m2redx.whtandroid.presentation.profile.EmergencyCardRoute
import com.m2redx.whtandroid.presentation.profile.ProfileRoute
import com.m2redx.whtandroid.presentation.profile.RhythmRoute
import com.m2redx.whtandroid.presentation.search.SearchRoute
import com.m2redx.whtandroid.presentation.settings.SettingsRoute
import com.m2redx.whtandroid.presentation.sharedlist.SharedListRoute
import com.m2redx.whtandroid.presentation.shopping.ShoppingListRoute
import com.m2redx.whtandroid.presentation.suggestion.SuggestionRoute
import com.m2redx.whtandroid.presentation.week.WeekRoute
import com.m2redx.whtandroid.presentation.workout.WorkoutRoute
import java.time.LocalDate

/**
 * Root of the UI: the tabbed main screen, and the screens that open on top of it.
 *
 * @param requestedRoute a screen to open now, asked for outside the app.
 */
@Composable
fun WhtApp(
    modifier: Modifier = Modifier,
    requestedRoute: Any? = null,
    onRequestedRouteOpened: () -> Unit = {},
    noticeViewModel: NoticeViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val workoutTitle = stringResource(R.string.event_category_workout)
    val notice by noticeViewModel.notice.collectAsStateWithLifecycle()
    var requestedDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    Box(modifier = modifier.background(MaterialTheme.colorScheme.background)) {
        NavHost(
            navController = navController,
            startDestination = MainRoute,
            enterTransition = { fadeIn(tween(FADE_MILLIS)) },
            exitTransition = { fadeOut(tween(FADE_MILLIS)) },
        ) {
            composable<MainRoute> {
                MainScreen(
                    requestedDate = requestedDate,
                    onRequestedDateShown = { requestedDate = null },
                    onCaptureClick = { date, isTyping ->
                        navController.navigate(CaptureRoute(date?.toEpochDay(), isTyping)) { launchSingleTop = true }
                    },
                    onEventClick = { item ->
                        if (item.meeting != null) {
                            context.openMeeting(item.meeting)
                        } else {
                            val route = item.event.contentRoute(item.scheduledDate) ?: EventFormRoute(eventId = item.event.id)
                            navController.navigate(route) { launchSingleTop = true }
                        }
                    },
                    menuActions = EventMenuActions(
                        onEdit = { navController.navigate(EventFormRoute(eventId = it.event.id)) { launchSingleTop = true } },
                        onMove = { items, date -> noticeViewModel.move(items.map { it.event }, date) },
                        onDelete = { noticeViewModel.delete(it.event) },
                        onHabit = { navController.navigate(HabitRoute(it.event.id)) { launchSingleTop = true } },
                    ),
                    onAddWorkoutClick = { date ->
                        navController.navigate(EventFormRoute(title = workoutTitle, epochDay = date.toEpochDay())) {
                            launchSingleTop = true
                        }
                    },
                    onAddExerciseClick = { item ->
                        val day = item.event.dayFor(item.scheduledDate)
                        navController.navigate(WorkoutRoute(day.eventId, day.date?.toEpochDay(), isAdding = true)) {
                            launchSingleTop = true
                        }
                    },
                    onAddFoodClick = { date, meal ->
                        navController.navigate(FoodPickerRoute(date.toEpochDay(), meal.name)) { launchSingleTop = true }
                    },
                    onSearchClick = { navController.navigate(SearchRoute) { launchSingleTop = true } },
                    onWeekClick = { navController.navigate(WeekRoute) { launchSingleTop = true } },
                    onSuggestionsClick = { navController.navigate(SuggestionRoute) { launchSingleTop = true } },
                    onSharedListClick = { navController.navigate(SharedListRoute) { launchSingleTop = true } },
                    onProfileClick = { navController.navigate(ProfileRoute) { launchSingleTop = true } },
                    onSettingsClick = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                )
            }
            composable<CaptureRoute> { entry ->
                val (epochDay, isTyping) = entry.toRoute<CaptureRoute>()
                // Naming the route keeps a double tap from closing the main screen as well.
                CaptureRoute(
                    isTyping = isTyping,
                    onClose = { navController.popBackStack<CaptureRoute>(inclusive = true) },
                    onConfirm = {
                        navController.navigate(EventFormRoute(title = it, epochDay = epochDay, isSpoken = true)) { launchSingleTop = true }
                    },
                )
            }
            composable<EventFormRoute> { entry ->
                val route = entry.toRoute<EventFormRoute>()
                EventFormRoute(
                    route = route,
                    onBack = { navController.popBackStack<EventFormRoute>(inclusive = true) },
                    onFinished = { outcome ->
                        val created = (outcome as? EventFormOutcome.Saved)?.takeIf { it.isNew }?.event
                        val content = created?.takeIf { route.petId == null }?.contentRoute(created.firstDate)
                        when (outcome) {
                            // The list or workout that opens is confirmation enough, and needs the room at the bottom.
                            is EventFormOutcome.Saved -> if (content == null) {
                                noticeViewModel.show(Notice.Saved(outcome.event, outcome.isNew, canShow = outcome.isElsewhere))
                            }
                            is EventFormOutcome.Deleted -> noticeViewModel.show(Notice.Deleted(outcome.undo))
                            EventFormOutcome.Gone -> Unit
                        }
                        if (route.petId != null) {
                            navController.popBackStack<EventFormRoute>(inclusive = true)
                        } else {
                            // Also closes the voice screen the text came from, or the screen the event was opened from.
                            // Other results may still be wanted, though.
                            if (!navController.popBackStack<SearchRoute>(inclusive = false)) {
                                navController.popBackStack<MainRoute>(inclusive = false)
                            }
                            content?.let { navController.navigate(it) }
                        }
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
            composable<SearchRoute> {
                SearchRoute(
                    onBack = { navController.popBackStack<SearchRoute>(inclusive = true) },
                    onResultClick = {
                        val route = it.event.contentRoute(it.date) ?: EventFormRoute(eventId = it.event.id)
                        navController.navigate(route) { launchSingleTop = true }
                    },
                )
            }
            composable<WeekRoute> {
                WeekRoute(onBack = { navController.popBackStack<WeekRoute>(inclusive = true) })
            }
            composable<SharedListRoute> {
                SharedListRoute(onBack = { navController.popBackStack<SharedListRoute>(inclusive = true) })
            }
            composable<SuggestionRoute> {
                SuggestionRoute(onBack = { navController.popBackStack<SuggestionRoute>(inclusive = true) })
            }
            composable<IntroRoute> {
                IntroScreen(onDone = { navController.popBackStack<IntroRoute>(inclusive = true) })
            }
            composable<CycleRoute> {
                CycleRoute(onBack = { navController.popBackStack<CycleRoute>(inclusive = true) })
            }
            composable<MedicineRoute> {
                MedicineRoute(onBack = { navController.popBackStack<MedicineRoute>(inclusive = true) })
            }
            composable<HabitRoute> { entry ->
                HabitRoute(
                    route = entry.toRoute(),
                    onBack = { navController.popBackStack<HabitRoute>(inclusive = true) },
                )
            }
            composable<ProfileRoute> {
                ProfileRoute(
                    onBack = { navController.popBackStack<ProfileRoute>(inclusive = true) },
                    onPetClick = { navController.navigate(PetRoute(it.id)) { launchSingleTop = true } },
                    onMedicinesClick = { navController.navigate(MedicineRoute) { launchSingleTop = true } },
                    onCycleClick = { navController.navigate(CycleRoute) { launchSingleTop = true } },
                    onRhythmClick = { navController.navigate(RhythmRoute) { launchSingleTop = true } },
                    onEmergencyCardClick = { navController.navigate(EmergencyCardRoute) { launchSingleTop = true } },
                )
            }
            composable<RhythmRoute> {
                RhythmRoute(onBack = { navController.popBackStack<RhythmRoute>(inclusive = true) })
            }
            composable<EmergencyCardRoute> {
                EmergencyCardRoute(onBack = { navController.popBackStack<EmergencyCardRoute>(inclusive = true) })
            }
            composable<PetRoute> { entry ->
                val route = entry.toRoute<PetRoute>()
                PetRoute(
                    route = route,
                    onBack = { navController.popBackStack<PetRoute>(inclusive = true) },
                    onAddCare = { care, title ->
                        navController.navigate(EventFormRoute(title = title, petId = route.petId, care = care.name)) {
                            launchSingleTop = true
                        }
                    },
                    onCareClick = {
                        navController.navigate(EventFormRoute(eventId = it.id, petId = route.petId)) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable<SettingsRoute> {
                SettingsRoute(
                    onBack = { navController.popBackStack<SettingsRoute>(inclusive = true) },
                    onIntroClick = { navController.navigate(IntroRoute) { launchSingleTop = true } },
                )
            }
        }
        // After the host, which has to know its screens first.
        LaunchedEffect(requestedRoute) {
            when (requestedRoute) {
                null -> return@LaunchedEffect
                // Nothing in particular, so whatever is open stays open.
                MainRoute -> Unit
                else -> {
                    // One voice screen is enough. Anything else stays below, because it may hold unsaved changes.
                    if (requestedRoute is CaptureRoute) navController.popBackStack<CaptureRoute>(inclusive = true)
                    navController.navigate(requestedRoute)
                }
            }
            onRequestedRouteOpened()
        }
        NoticeHost(
            notice = notice,
            onAction = {
                when (it) {
                    is Notice.Undoable -> noticeViewModel.undo(it)
                    is Notice.Saved -> {
                        noticeViewModel.dismiss(it)
                        requestedDate = it.event.firstDate
                        navController.popBackStack<MainRoute>(inclusive = false)
                    }
                    Notice.Failed -> Unit
                }
            },
            onDismiss = noticeViewModel::dismiss,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
