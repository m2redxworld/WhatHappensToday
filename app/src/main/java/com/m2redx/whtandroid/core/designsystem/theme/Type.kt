package com.m2redx.whtandroid.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.m2redx.whtandroid.R

@OptIn(ExperimentalTextApi::class)
private fun sora(weight: FontWeight) = Font(
    resId = R.font.sora,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

private val Sora = FontFamily(sora(FontWeight.Normal), sora(FontWeight.Medium), sora(FontWeight.SemiBold))

internal val WhtTypography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = Sora),
        displayMedium = displayMedium.copy(fontFamily = Sora),
        displaySmall = displaySmall.copy(fontFamily = Sora),
        headlineLarge = headlineLarge.copy(fontFamily = Sora),
        headlineMedium = headlineMedium.copy(fontFamily = Sora, fontWeight = FontWeight.Medium),
        headlineSmall = headlineSmall.copy(fontFamily = Sora, fontWeight = FontWeight.Medium),
        titleLarge = titleLarge.copy(fontFamily = Sora, fontWeight = FontWeight.Medium),
        titleMedium = titleMedium.copy(fontFamily = Sora, fontWeight = FontWeight.Medium),
        titleSmall = titleSmall.copy(fontFamily = Sora),
        bodyLarge = bodyLarge.copy(fontFamily = Sora),
        bodyMedium = bodyMedium.copy(fontFamily = Sora),
        bodySmall = bodySmall.copy(fontFamily = Sora),
        labelLarge = labelLarge.copy(fontFamily = Sora),
        labelMedium = labelMedium.copy(fontFamily = Sora),
        labelSmall = labelSmall.copy(fontFamily = Sora),
    )
}
