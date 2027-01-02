package com.m2redx.whtandroid.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.em
import com.m2redx.whtandroid.R

/** @param opticalSize the font draws tighter and sharper letters for larger sizes. */
@OptIn(ExperimentalTextApi::class)
private fun bricolage(weight: FontWeight, opticalSize: Float) = Font(
    resId = R.font.bricolage_grotesque,
    weight = weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.Setting("opsz", opticalSize),
    ),
)

private val TextFamily = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { bricolage(it, 16f) },
)

private val HeadlineFamily = FontFamily(listOf(FontWeight.Bold, FontWeight.ExtraBold).map { bricolage(it, 72f) })

private fun TextStyle.asHeadline() =
    copy(fontFamily = HeadlineFamily, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.02).em, lineBreak = LineBreak.Heading)

private fun TextStyle.asText(weight: FontWeight = FontWeight.Medium) = 
    copy(fontFamily = TextFamily, fontWeight = weight, letterSpacing = 0.em)

internal val WhtTypography = Typography().run {
    copy(
        displayLarge = displayLarge.asHeadline(),
        displayMedium = displayMedium.asHeadline(),
        displaySmall = displaySmall.asHeadline(),
        headlineLarge = headlineLarge.asHeadline(),
        headlineMedium = headlineMedium.asHeadline(),
        headlineSmall = headlineSmall.asHeadline(),
        titleLarge = titleLarge.asText(FontWeight.Bold),
        titleMedium = titleMedium.asText(FontWeight.Bold),
        titleSmall = titleSmall.asText(FontWeight.Bold),
        bodyLarge = bodyLarge.asText(),
        bodyMedium = bodyMedium.asText(),
        bodySmall = bodySmall.asText(),
        labelLarge = labelLarge.asText(FontWeight.SemiBold),
        labelMedium = labelMedium.asText(),
        labelSmall = labelSmall.asText(),
    )
}
