package com.m2redx.whtandroid.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

internal val LightColors = lightColorScheme(
    primary = Color(0xFF7437C8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEBE0FB),
    onPrimaryContainer = Color(0xFF4D1FA3),
    inversePrimary = Color(0xFFC58BF2),
    secondary = Color(0xFF5D516F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCC6F8),
    onSecondaryContainer = Color(0xFF1F1530),
    tertiary = Color(0xFF7437C8),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEBE0FB),
    onTertiaryContainer = Color(0xFF4D1FA3),
    background = Color(0xFFF3EEFB),
    onBackground = Color(0xFF1F1530),
    surface = Color(0xFFF3EEFB),
    onSurface = Color(0xFF1F1530),
    surfaceVariant = Color(0xFFE6DCF5),
    onSurfaceVariant = Color(0xFF5D516F),
    surfaceTint = Color(0xFF7437C8),
    inverseSurface = Color(0xFF2B2138),
    inverseOnSurface = Color(0xFFF6F3FB),
    outline = Color(0xFF8D7BA8),
    outlineVariant = Color(0xFFD9CBEE),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDDD2EC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAF7FE),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE6DCF5),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFC58BF2),
    onPrimary = Color(0xFF1C1329),
    primaryContainer = Color(0xFF221A30),
    onPrimaryContainer = Color(0xFFF6F3FB),
    inversePrimary = Color(0xFF7437C8),
    secondary = Color(0xFFB9B3C6),
    onSecondary = Color(0xFF1C1329),
    secondaryContainer = Color(0xFF4A2A78),
    onSecondaryContainer = Color(0xFFF6F3FB),
    tertiary = Color(0xFFC58BF2),
    onTertiary = Color(0xFF1C1329),
    tertiaryContainer = Color(0xFF221A30),
    onTertiaryContainer = Color(0xFFF6F3FB),
    background = Color(0xFF0C0B10),
    onBackground = Color(0xFFF6F3FB),
    surface = Color(0xFF0C0B10),
    onSurface = Color(0xFFF6F3FB),
    surfaceVariant = Color(0xFF2A2831),
    onSurfaceVariant = Color(0xFFB9B3C6),
    surfaceTint = Color(0xFFC58BF2),
    inverseSurface = Color(0xFFE9E4F1),
    inverseOnSurface = Color(0xFF1F1530),
    outline = Color(0xFF7A748A),
    outlineVariant = Color(0xFF322F3B),
    surfaceBright = Color(0xFF2A2831),
    surfaceDim = Color(0xFF0C0B10),
    surfaceContainerLowest = Color(0xFF08070B),
    surfaceContainerLow = Color(0xFF141219),
    surfaceContainer = Color(0xFF1A1820),
    surfaceContainerHigh = Color(0xFF24212B),
    surfaceContainerHighest = Color(0xFF2F2B38),
)

/** Brand colours Material has no role for. */
@Immutable
data class BrandColors(
    /** Fills the microphone, completed checks and the selected option. White content goes on top. */
    val accent: Brush,
    /** Light in the top corner of a screen. */
    val glow: Color,
    /** Unfilled part of a progress bar. */
    val track: Color,
    /** Runs around the circle on the voice screen. Starts and ends with the same colour. */
    val halo: List<Color>,
    val summaryCard: Color,
    val selectedTab: Color,
    val onSelectedTab: Color,
    /** Stands out from all the purple. */
    val bubble: Color,
    val onBubble: Color,

    /** Carbohydrates, protein and fat, in this order. Told apart with colour blindness too. */
    val macros: List<Color>,
)

private val HaloColors = listOf(
    Color(0xFFFF9DF0),
    Color(0xFFE9A6FF),
    Color(0xFF8F5BF0),
    Color(0xFF4A1FC4),
    Color(0xFF7D3FF0),
    Color(0xFFFF9DF0),
)

internal val LightBrandColors = BrandColors(
    accent = Brush.linearGradient(listOf(Color(0xFFA86CF0), Color(0xFF5A28B8))),
    glow = Color(0x57B278F5),
    track = Color(0xFFD3C1EE),
    halo = HaloColors,
    summaryCard = Color(0xFFFFFFFF),
    selectedTab = Color(0xFFEBE0FB),
    onSelectedTab = Color(0xFF4D1FA3),
    bubble = Color(0xFFFFC24D),
    onBubble = Color(0xFF1F1530),
    macros = listOf(Color(0xFF7437C8), Color(0xFF0E9F8E), Color(0xFFE08A00)),
)

internal val DarkBrandColors = BrandColors(
    accent = Brush.linearGradient(listOf(Color(0xFFC58BF2), Color(0xFF5B2A9D))),
    glow = Color(0x6B7E48BE),
    track = Color(0xFF443659),
    halo = HaloColors,
    summaryCard = Color(0xFF221A30),
    selectedTab = Color(0xFFFFFFFF),
    onSelectedTab = Color(0xFF15121B),
    bubble = Color(0xFFFFC24D),
    onBubble = Color(0xFF1F1530),
    macros = listOf(Color(0xFFA972E8), Color(0xFF1FA896), Color(0xFFC98500)),
)

internal val LocalBrandColors = staticCompositionLocalOf { DarkBrandColors }
