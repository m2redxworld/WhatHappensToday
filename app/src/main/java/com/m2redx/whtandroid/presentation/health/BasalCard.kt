package com.m2redx.whtandroid.presentation.health

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.domain.model.BasalMetabolism

@Composable
internal fun BasalCard(basal: BasalMetabolism, onAddInfoClick: () -> Unit, modifier: Modifier = Modifier) {
    CardSection(title = stringResource(R.string.basal_title), modifier = modifier) {
        val note = when (basal) {
            is BasalMetabolism.Known -> R.string.basal_explanation
            BasalMetabolism.MissingInfo -> R.string.basal_missing
            BasalMetabolism.AdultsOnly -> R.string.basal_adults_only
        }
        Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
            if (basal is BasalMetabolism.Known) {
                Text(
                    text = stringResource(R.string.basal_value, basal.calories.toDouble().toNumberText()),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = stringResource(note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (basal == BasalMetabolism.MissingInfo) {
            TextButton(onClick = onAddInfoClick, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.basal_add_info))
            }
        }
    }
}
