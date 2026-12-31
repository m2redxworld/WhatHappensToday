package com.m2redx.whtandroid

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.m2redx.whtandroid.domain.model.ThemePreference
import com.m2redx.whtandroid.domain.repository.EventRepository
import com.m2redx.whtandroid.domain.repository.ProfileRepository
import com.m2redx.whtandroid.domain.repository.SettingsRepository
import com.m2redx.whtandroid.presentation.navigation.CaptureRoute
import com.m2redx.whtandroid.presentation.navigation.EventFormRoute
import com.m2redx.whtandroid.presentation.navigation.MainRoute
import com.m2redx.whtandroid.presentation.navigation.contentRoute
import com.m2redx.whtandroid.presentation.widget.WidgetLink
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    profileRepository: ProfileRepository,
    private val eventRepository: EventRepository,
) : ViewModel() {

    private val _requestedRoute = MutableStateFlow<Any?>(null)

    /** A screen that was asked for on the widget and has not been opened yet. */
    val requestedRoute: StateFlow<Any?> = _requestedRoute.asStateFlow()

    fun open(link: WidgetLink) {
        viewModelScope.launch {
            _requestedRoute.value = when (link) {
                WidgetLink.Today -> MainRoute
                is WidgetLink.Capture -> CaptureRoute(epochDay = link.date?.toEpochDay(), isTyping = link.isTyping)
                is WidgetLink.Plan -> eventRepository.getEvent(link.eventId)?.let {
                    it.contentRoute(link.scheduledDate) ?: EventFormRoute(eventId = it.id)
                }
            }
        }
    }

    fun onRequestedRouteOpened() {
        _requestedRoute.value = null
    }

    /** Null until the saved choice is read, so the app never starts in the wrong theme. */
    val theme: StateFlow<ThemePreference?> =
        settingsRepository.theme.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Null until it is read, so the welcome never flashes by. */
    val isWelcomed: StateFlow<Boolean?> =
        profileRepository.isWelcomed.stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
