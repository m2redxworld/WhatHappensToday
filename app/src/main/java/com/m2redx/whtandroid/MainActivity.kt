package com.m2redx.whtandroid

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.core.designsystem.component.BarBackgrounds
import com.m2redx.whtandroid.core.designsystem.component.LocalBarBackgrounds
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.ThemePreference
import com.m2redx.whtandroid.presentation.WhtApp
import com.m2redx.whtandroid.presentation.welcome.WelcomeRoute
import com.m2redx.whtandroid.presentation.widget.WidgetLink
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Otherwise it was opened already, before the activity was recreated.
        if (savedInstanceState == null) WidgetLink.from(intent)?.let(viewModel::open)
        setContent {
            val theme by viewModel.theme.collectAsStateWithLifecycle()
            val isWelcomed by viewModel.isWelcomed.collectAsStateWithLifecycle()
            val darkTheme = when (theme) {
                null -> return@setContent
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            // The status bar icons must follow the app's theme, which can differ from the device's.
            val bars = remember { mutableStateOf<BarBackgrounds?>(null) }
            LaunchedEffect(darkTheme, bars.value) {
                fun style(isDark: Boolean) = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark }
                enableEdgeToEdge(
                    statusBarStyle = style(bars.value?.isStatusBarDark ?: darkTheme),
                    navigationBarStyle = style(bars.value?.isNavigationBarDark ?: darkTheme),
                )
            }

            CompositionLocalProvider(LocalBarBackgrounds provides bars) {
                WhtTheme(darkTheme = darkTheme) {
                    when (isWelcomed) {
                        null -> Unit
                        false -> WelcomeRoute()
                        true -> {
                            val requestedRoute by viewModel.requestedRoute.collectAsStateWithLifecycle()
                            WhtApp(requestedRoute = requestedRoute, onRequestedRouteOpened = viewModel::onRequestedRouteOpened)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        WidgetLink.from(intent)?.let(viewModel::open)
    }
}
