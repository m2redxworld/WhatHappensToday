package com.m2redx.whtandroid.presentation.profile

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.BloodType
import com.m2redx.whtandroid.domain.model.HealthInfo
import com.m2redx.whtandroid.domain.model.PersonalDetails
import com.m2redx.whtandroid.presentation.DetailHeader
import com.m2redx.whtandroid.presentation.suggestion.RhythmCard
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** When the user sleeps, eats and works. */
@Composable
fun RhythmRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: ProfileViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val failedMessage = stringResource(R.string.form_failed)
    uiState?.let { state ->
        LaunchedEffect(state.hasFailed) {
            if (state.hasFailed) {
                snackbarHostState.showSnackbar(failedMessage)
                viewModel.onFailureShown()
            }
        }
        SubScreen(stringResource(R.string.rhythm_page_title), onBack, modifier, snackbarHostState) {
            // Medicines have a place of their own in the profile.
            RhythmCard(state.rhythm, viewModel::setRhythm, asksMedicines = false)
            Note(stringResource(R.string.rhythm_use))
        }
    }
}

/** What someone who helps has to know, large and without anything else. */
@Composable
fun EmergencyCardRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    uiState?.let { EmergencyCardScreen(it, LocalDate.now(), onDial = context::dial, onBack, modifier) }
}

@Composable
internal fun EmergencyCardScreen(
    uiState: ProfileUiState,
    today: LocalDate,
    onDial: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) = SubScreen(stringResource(R.string.emergency_card), onBack, modifier) {
    val health = uiState.details.health
    CardSection(title = stringResource(R.string.emergency_card_person)) {
        uiState.profile?.name?.let { Fact(stringResource(R.string.profile_field_name), it) }
        uiState.body.birthDate?.let {
            val age = ChronoUnit.YEARS.between(it, today).toInt()
            Fact(stringResource(R.string.emergency_age), stringResource(R.string.emergency_age_value, age, it.toBirthDateText()))
        }
        // Said when it is missing, because it may not be guessed.
        Fact(
            stringResource(R.string.emergency_blood_type),
            health.bloodType?.text ?: stringResource(R.string.body_unknown),
        )
        health.conditions?.let { Fact(stringResource(R.string.emergency_conditions), it) }
        val allergies = listOfNotNull(health.allergies) +
            uiState.details.eating.allergens.sorted().map { stringResource(it.label) }
        if (allergies.isNotEmpty()) Fact(stringResource(R.string.emergency_card_allergies), allergies.joinToString())
        if (uiState.medicines.isNotEmpty()) {
            Fact(stringResource(R.string.medicine_title), uiState.medicines.joinToString { it.name })
        }
    }
    if (health.contactName != null || health.contactPhone != null) {
        CardSection(title = stringResource(R.string.emergency_contact)) {
            health.contactName?.let { Text(it, style = MaterialTheme.typography.headlineSmall) }
            health.contactPhone?.let { phone ->
                Text(phone, style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = { onDial(phone) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                ) {
                    Text(stringResource(R.string.emergency_call, health.contactName ?: phone))
                }
            }
        }
    }
    OutlinedButton(
        onClick = { onDial(EMERGENCY_NUMBER) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
    ) {
        Text(stringResource(R.string.emergency_call, EMERGENCY_NUMBER))
    }
    Note(stringResource(R.string.emergency_card_hint))
}

@Composable
private fun Fact(label: String, value: String) = Column(Modifier.semantics(mergeDescendants = true) {}) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(text = value, style = MaterialTheme.typography.titleLarge)
}

/** Only fills in the number; the user presses the call button themselves, so no permission is needed. */
private fun Context.dial(number: String) {
    try {
        startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.emergency_no_phone, Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun SubScreen(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    content: @Composable ColumnScope.() -> Unit,
) = Scaffold(
    modifier = modifier
        .fillMaxSize()
        .screenBackground(),
    topBar = { DetailHeader(title, details = emptyList(), onBack) },
    snackbarHost = { SnackbarHost(snackbarHostState) },
    containerColor = Color.Transparent,
    contentColor = MaterialTheme.colorScheme.onBackground,
    contentWindowInsets = WindowInsets.safeDrawing,
) { innerPadding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            content = content,
        )
    }
}

private const val EMERGENCY_NUMBER = "112"

@PreviewLightDark
@Composable
private fun EmergencyCardPreview() {
    val health = HealthInfo(BloodType.A_POSITIVE, "Astım", contactName = "Ada Yılmaz", contactPhone = "0500 000 00 00")
    WhtTheme {
        EmergencyCardScreen(
            uiState = ProfileUiState(profile = null, details = PersonalDetails(health = health)),
            today = LocalDate.of(2026, 12, 24),
            onDial = {},
            onBack = {},
        )
    }
}
