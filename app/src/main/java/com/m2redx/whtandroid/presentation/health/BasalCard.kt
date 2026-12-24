package com.m2redx.whtandroid.presentation.health

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.EmptyCard
import com.m2redx.whtandroid.domain.model.BasalMetabolism

@Composable
internal fun BasalCard(basal: BasalMetabolism, onAddInfoClick: () -> Unit, modifier: Modifier = Modifier) {
    val title = stringResource(R.string.basal_title)
    when (basal) {
        is BasalMetabolism.Known -> KnownBasal(title, basal, modifier)
        BasalMetabolism.MissingInfo ->
            EmptyCard(title, modifier, action = stringResource(R.string.basal_add_info), onClick = onAddInfoClick)
        BasalMetabolism.AdultsOnly -> EmptyCard(title, modifier, note = stringResource(R.string.basal_adults_only))
    }
}

@Composable
private fun KnownBasal(title: String, basal: BasalMetabolism.Known, modifier: Modifier) {
    CardSection(title = title, modifier = modifier) {
        Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
            Text(
                text = stringResource(R.string.basal_value, basal.calories.toDouble().toNumberText()),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.basal_explanation),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
