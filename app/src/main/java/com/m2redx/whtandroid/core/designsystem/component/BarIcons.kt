package com.m2redx.whtandroid.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf

/** Whether what lies behind the system's bars is dark, so that their icons must be light. */
data class BarBackgrounds(val isStatusBarDark: Boolean, val isNavigationBarDark: Boolean)

/** Null while the screen looks the way the theme says. */
val LocalBarBackgrounds = staticCompositionLocalOf<MutableState<BarBackgrounds?>> { mutableStateOf(null) }

/** For screens that do not follow the theme behind the system's bars. */
@Composable
fun BarIcons(isStatusBarDark: Boolean, isNavigationBarDark: Boolean) {
    val current = LocalBarBackgrounds.current
    DisposableEffect(current, isStatusBarDark, isNavigationBarDark) {
        val own = BarBackgrounds(isStatusBarDark, isNavigationBarDark)
        current.value = own
        onDispose { if (current.value === own) current.value = null }
    }
}
