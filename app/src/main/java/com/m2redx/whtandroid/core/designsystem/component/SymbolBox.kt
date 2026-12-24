package com.m2redx.whtandroid.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/** An emoji as a small picture. Only for decoration: the words belong next to it. */
@Composable
fun SymbolBox(symbol: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        // Fits the box at every font size.
        val size = with(LocalDensity.current) { 21.dp.toSp() }
        Text(
            text = symbol,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = size, lineHeight = size * 1.2f),
        )
    }
}
