package com.m2redx.whtandroid.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor

internal val LightColors = lightColorScheme(
    primary = Color(0xFF6A2BD9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE9DBFF),
    onPrimaryContainer = Color(0xFF4A1AA3),
    inversePrimary = Color(0xFFC7A6FF),
    secondary = Color(0xFF5D4A85),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCC6FF),
    onSecondaryContainer = Color(0xFF2A0F52),
    tertiary = Color(0xFF6A2BD9),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE9DBFF),
    onTertiaryContainer = Color(0xFF4A1AA3),
    background = Color(0xFFF6F0FF),
    onBackground = Color(0xFF2A0F52),
    surface = Color(0xFFF6F0FF),
    onSurface = Color(0xFF2A0F52),
    surfaceVariant = Color(0xFFE6DAFA),
    onSurfaceVariant = Color(0xFF5D4A85),
    surfaceTint = Color(0xFF6A2BD9),
    inverseSurface = Color(0xFF2A0F52),
    inverseOnSurface = Color(0xFFF6F0FF),
    outline = Color(0xFF8570B0),
    outlineVariant = Color(0xFFDACBF5),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE0D3F5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBF8FF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE6DAFA),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFC7A6FF),
    onPrimary = Color(0xFF2A0F52),
    primaryContainer = Color(0xFF3A1685),
    onPrimaryContainer = Color(0xFFF6F0FF),
    inversePrimary = Color(0xFF6A2BD9),
    secondary = Color(0xFFC6B7E6),
    onSecondary = Color(0xFF2A0F52),
    secondaryContainer = Color(0xFF5B2BB8),
    onSecondaryContainer = Color(0xFFF6F0FF),
    tertiary = Color(0xFFC7A6FF),
    onTertiary = Color(0xFF2A0F52),
    tertiaryContainer = Color(0xFF3A1685),
    onTertiaryContainer = Color(0xFFF6F0FF),
    background = Color(0xFF1B0A3D),
    onBackground = Color(0xFFF6F0FF),
    surface = Color(0xFF1B0A3D),
    onSurface = Color(0xFFF6F0FF),
    surfaceVariant = Color(0xFF3D2370),
    onSurfaceVariant = Color(0xFFC6B7E6),
    surfaceTint = Color(0xFFC7A6FF),
    inverseSurface = Color(0xFFEDE3FF),
    inverseOnSurface = Color(0xFF2A0F52),
    outline = Color(0xFF9A85C9),
    outlineVariant = Color(0xFF44297B),
    surfaceBright = Color(0xFF3D2370),
    surfaceDim = Color(0xFF1B0A3D),
    surfaceContainerLowest = Color(0xFF150730),
    surfaceContainerLow = Color(0xFF221049),
    surfaceContainer = Color(0xFF2A1458),
    surfaceContainerHigh = Color(0xFF351B6B),
    surfaceContainerHighest = Color(0xFF44297B),
)

/** Brand colours Material has no role for. */
@Immutable
data class BrandColors(
    val isDark: Boolean,
    /** Fills the microphone, completed checks and the selected option. White content goes on top. */
    val accent: Brush,
    /** Light in the top corner of a screen. */
    val glow: Color,
    /** Unfilled part of a progress bar. */
    val track: Color,
    /** Runs around the circle on the voice screen. Starts and ends with the same colour. */
    val halo: List<Color>,
    val summaryCard: Color,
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
    isDark = false,
    accent = SolidColor(Color(0xFF6A2BD9)),
    glow = Color(0x57B278F5),
    track = Color(0xFFD8C7F2),
    halo = HaloColors,
    summaryCard = Color(0xFFFFFFFF),
    bubble = Color(0xFFFFC740),
    onBubble = Color(0xFF2A0F52),
    macros = listOf(Color(0xFF6A2BD9), Color(0xFF0E9F8E), Color(0xFFE08A00)),
)

internal val DarkBrandColors = BrandColors(
    isDark = true,
    accent = SolidColor(Color(0xFF7C3BEB)),
    glow = Color(0x6B7E48BE),
    track = Color(0xFF4A2F80),
    halo = HaloColors,
    summaryCard = Color(0xFF2A1458),
    bubble = Color(0xFFFFC740),
    onBubble = Color(0xFF2A0F52),
    macros = listOf(Color(0xFFA972E8), Color(0xFF1FA896), Color(0xFFC98500)),
)

internal val LocalBrandColors = staticCompositionLocalOf { DarkBrandColors }
