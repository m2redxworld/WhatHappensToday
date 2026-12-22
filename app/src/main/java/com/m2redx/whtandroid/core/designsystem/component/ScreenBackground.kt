package com.m2redx.whtandroid.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.core.designsystem.theme.brandColors

/** The page colour with a soft light in the top end corner. */
@Composable
fun Modifier.screenBackground(): Modifier {
    val glow = MaterialTheme.brandColors.glow
    return background(MaterialTheme.colorScheme.background).drawBehind {
        val radius = 210.dp.toPx()
        val center = Offset(size.width - 90.dp.toPx(), 50.dp.toPx())
        drawCircle(
            brush = Brush.radialGradient(listOf(glow, Color.Transparent), center, radius),
            radius = radius,
            center = center,
        )
    }
}
