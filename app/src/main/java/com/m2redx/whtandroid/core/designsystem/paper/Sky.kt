package com.m2redx.whtandroid.core.designsystem.paper

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import java.time.LocalTime

enum class SkyTime { DAY, EVENING, NIGHT }

/** In the dark theme it is always night. */
fun skyTimeAt(time: LocalTime, isDark: Boolean): SkyTime = when {
    isDark || time.hour < 6 || time.hour >= 20 -> SkyTime.NIGHT
    time.hour < 17 -> SkyTime.DAY
    else -> SkyTime.EVENING
}

/** The colours of a landscape, from the sky down to the ground. */
@Immutable
data class SkyColors(
    val sky: Paper,
    /** Around the sun, from the largest to the smallest. */
    val rings: List<Color>,
    val sun: Color,
    /** For what lies behind. */
    val past: Paper,
    val hills: List<Paper>,
    val ground: Paper,
) {
    /** Keeps neighbours apart: a few hills are spread over all shades, many end in two that take turns. */
    fun hill(index: Int, count: Int): Paper = when {
        count <= (hills.size + 1) / 2 -> hills[index * 2]
        index < hills.size -> hills[index]
        else -> hills[hills.size - 2 + (index - hills.size) % 2]
    }
}

val SkyTime.colors: SkyColors
    get() = when (this) {
        SkyTime.DAY -> DayColors
        SkyTime.EVENING -> EveningColors
        SkyTime.NIGHT -> NightColors
    }

private fun inked(vararg colors: Long) = colors.map { Paper(Color(it), Ink) }
private fun whitened(vararg colors: Long) = colors.map { Paper(Color(it), PaperWhite) }

private val DayColors = SkyColors(
    sky = Paper(Color(0xFFA9D8FF), Ink),
    rings = listOf(Color(0xFFBFE3FF), Color(0xFFD8EFFF), Color(0xFFFFF3CF)),
    sun = Sunny,
    past = Paper(Color(0xFFC4EFDA), Ink),
    hills = inked(0xFF8FDDB9, 0xFF6CCEA8, 0xFF4DBE98) + whitened(0xFF1A7467, 0xFF17665F),
    ground = Paper(Color(0xFF0E4A49), PaperWhite),
)

private val EveningColors = SkyColors(
    sky = Paper(Coral, Ink),
    rings = listOf(Color(0xFFFF9467), Color(0xFFFFAC70), Color(0xFFFFC97C)),
    sun = Cream,
    past = Paper(Color(0xFFFFE0AD), Ink),
    hills = whitened(0xFF6A2BD9, 0xFF5A22BE, 0xFF4A1AA3, 0xFF401593, 0xFF361179),
    ground = Paper(Ink, PaperWhite),
)

private val NightColors = SkyColors(
    sky = Paper(Color(0xFF1B0A3D), PaperWhite),
    rings = listOf(Color(0xFF260F50), Color(0xFF321761), Color(0xFF432177)),
    sun = Cream,
    past = Paper(Color(0xFF6C3BC6), PaperWhite),
    hills = whitened(0xFF5B2BB8, 0xFF4A20A0, 0xFF3A1685, 0xFF321275, 0xFF2A0F62),
    ground = Paper(Color(0xFF1F0A4A), PaperWhite),
)
