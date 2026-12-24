package com.m2redx.whtandroid.presentation.food

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.m2redx.whtandroid.core.designsystem.component.SymbolBox
import com.m2redx.whtandroid.domain.food.FoodCatalog

@Composable
internal fun FoodSymbol(name: String, modifier: Modifier = Modifier) =
    SymbolBox(remember(name) { FoodCatalog.symbolOf(name) }, modifier)
