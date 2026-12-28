package com.m2redx.whtandroid.presentation.welcome

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.presentation.intro.IntroScreen
import com.m2redx.whtandroid.presentation.profile.BodyFields
import com.m2redx.whtandroid.presentation.profile.toInput
import java.time.LocalDate

@Composable
fun WelcomeRoute(modifier: Modifier = Modifier, viewModel: WelcomeViewModel = hiltViewModel()) {
    val known by viewModel.known.collectAsStateWithLifecycle()
    val hasFailed by viewModel.hasFailed.collectAsStateWithLifecycle()
    var isIntroduced by rememberSaveable { mutableStateOf(false) }
    if (!isIntroduced) {
        IntroScreen(onDone = { isIntroduced = true }, modifier = modifier)
        return
    }
    val connection by viewModel.connection.collectAsStateWithLifecycle()
    var isGuest by rememberSaveable { mutableStateOf(false) }
    val activity = LocalActivity.current
    known?.let {
        if (connection.canConnect && !it.hasAccount && !isGuest) {
            StartScreen(
                connection = connection,
                onConnect = { activity?.let(viewModel::connectGoogle) },
                onGuest = { isGuest = true },
                modifier = modifier,
            )
        } else {
            WelcomeScreen(it, hasFailed, viewModel::save, viewModel::skip, viewModel::onFailureShown, modifier)
        }
    }
}

@Composable
internal fun WelcomeScreen(
    known: KnownInfo,
    hasFailed: Boolean,
    onSave: (String, BodyInfo) -> Unit,
    onSkip: () -> Unit,
    onFailureShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable { mutableStateOf(known.name) }
    var input by rememberSaveable { mutableStateOf(known.body.toInput()) }
    val today = LocalDate.now()
    val body = input.toBody(today)
    val snackbarHostState = remember { SnackbarHostState() }
    val failedMessage = stringResource(R.string.form_failed)
    LaunchedEffect(hasFailed) {
        if (hasFailed) {
            snackbarHostState.showSnackbar(failedMessage)
            onFailureShown()
        }
    }
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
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
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text(
                    text = stringResource(R.string.welcome_title),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = stringResource(R.string.welcome_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CardSection(title = stringResource(R.string.profile_you)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.profile_field_name)) },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                    )
                    BodyFields(input, today, onChange = { input = it })
                }
                Text(
                    text = stringResource(R.string.welcome_privacy),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Button(
                        onClick = { body?.let { onSave(name, it) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        enabled = body != null,
                    ) {
                        Text(stringResource(R.string.welcome_save), style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = onSkip) { Text(stringResource(R.string.welcome_skip)) }
                }
            }
        }
    }
}

private const val MAX_NAME_LENGTH = 50

@PreviewLightDark
@Composable
private fun WelcomePreview() {
    WhtTheme { WelcomeScreen(KnownInfo("", BodyInfo()), false, { _, _ -> }, {}, {}) }
}
