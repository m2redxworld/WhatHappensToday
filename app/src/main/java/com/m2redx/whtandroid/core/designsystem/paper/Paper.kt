package com.m2redx.whtandroid.core.designsystem.paper

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** A sheet of coloured paper and what can be read on it. */
@Immutable
data class Paper(val color: Color, val content: Color)

internal val Ink = Color(0xFF2A0F52)
internal val PaperWhite = Color(0xFFF6F0FF)
internal val Sunny = Color(0xFFFFC740)
internal val Coral = Color(0xFFFF7F5C)
internal val Blush = Color(0xFFFFB3D1)
internal val Lilac = Color(0xFFC7A6FF)
internal val Mint = Color(0xFF9EE6C6)
internal val SkyBlue = Color(0xFF8CC8FF)
internal val Cream = Color(0xFFFFF1C2)
internal val Violet = Color(0xFF6A2BD9)

/** For what asks for attention, at any time of day. */
val AttentionPaper = Paper(Sunny, Ink)

/** For when the one above already is [AttentionPaper]. */
val SecondAttentionPaper = Paper(Color(0xFFFFDB80), Ink)

/** For what earlier days have left behind. */
val LeftoverPaper = Paper(Blush, Ink)
