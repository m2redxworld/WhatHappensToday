package com.m2redx.whtandroid.presentation.capture

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.saidElsewhere
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.core.designsystem.theme.brandColors
import com.m2redx.whtandroid.domain.speech.SpeechFailure
import com.m2redx.whtandroid.presentation.openAppSettings

/**
 * @param isTyping whether to open with the keyboard instead of the microphone.
 * @param onConfirm receives the text to create an event from.
 */
@Composable
fun CaptureRoute(
    isTyping: Boolean,
    onClose: () -> Unit,
    onConfirm: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CaptureViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.startListening() else viewModel.onPermissionDenied()
    }
    val start = {
        if (context.canRecordAudio()) {
            viewModel.startListening()
        } else {
            permissionRequest.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // The user already chose between speaking and typing, so begin right away, but only once: not after a rotation or
    // when coming back from the form.
    val textFocus = remember { FocusRequester() }
    var hasStarted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!hasStarted) {
            hasStarted = true
            if (isTyping) textFocus.requestFocus() else start()
        }
    }
    val activity = LocalActivity.current
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        // Never listen in the background, but keep going when the phone is only rotated.
        if (activity?.isChangingConfigurations != true) viewModel.cancelListening()
    }

    CaptureScreen(
        uiState = uiState,
        isTyping = isTyping,
        textFocus = textFocus,
        onTextChange = viewModel::setText,
        onTextFocus = viewModel::cancelListening,
        onStart = start,
        onFinish = viewModel::finishListening,
        onOpenPermissions = { context.openAppSettings() },
        onClose = onClose,
        onConfirm = {
            viewModel.cancelListening()
            onConfirm(uiState.text.trim())
        },
        modifier = modifier,
    )
}

private fun Context.canRecordAudio() =
    ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaptureScreen(
    uiState: CaptureUiState,
    isTyping: Boolean,
    textFocus: FocusRequester,
    onTextChange: (String) -> Unit,
    onTextFocus: () -> Unit,
    onStart: () -> Unit,
    onFinish: () -> Unit,
    onOpenPermissions: () -> Unit,
    onClose: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    // In landscape a full-size circle would push the text off the screen.
    val isShort = LocalWindowInfo.current.containerDpSize.height < 480.dp
    // With the keyboard open as well, fixed buttons would leave no room for the text.
    val areControlsInline = isShort && WindowInsets.isImeVisible
    val controls = @Composable {
        Controls(
            canConfirm = uiState.text.isNotBlank(),
            isRecording = uiState.phase == CapturePhase.STARTING || uiState.phase == CapturePhase.LISTENING,
            onStart = {
                focusManager.clearFocus()
                onStart()
            },
            onFinish = onFinish,
            onClose = onClose,
            onConfirm = onConfirm,
        )
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Nothing has to do with a voice until the microphone is used after all.
            var hasUsedVoice by rememberSaveable { mutableStateOf(!isTyping) }
            if (uiState.phase != CapturePhase.IDLE || uiState.failure != null) hasUsedVoice = true
            Text(
                text = if (hasUsedVoice) statusText(uiState) else stringResource(R.string.capture_type_example),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (hasUsedVoice) {
                VoiceHalo(
                    isActive = uiState.phase == CapturePhase.LISTENING,
                    level = uiState.level,
                    size = if (isShort) 88.dp else 208.dp,
                    modifier = Modifier.padding(vertical = if (isShort) 20.dp else 56.dp),
                )
            } else {
                Spacer(modifier = Modifier.height(if (isShort) 20.dp else 56.dp))
            }
            TranscriptField(
                text = uiState.text,
                onTextChange = onTextChange,
                onFocus = onTextFocus,
                modifier = Modifier.focusRequester(textFocus),
            )
            Hint(uiState = uiState, onOpenPermissions = onOpenPermissions)
            if (areControlsInline) controls()
        }
        if (!areControlsInline) controls()
    }
}

@Composable
private fun statusText(uiState: CaptureUiState) = when (uiState.phase) {
    CapturePhase.IDLE -> stringResource(R.string.capture_status_idle)
    CapturePhase.STARTING -> stringResource(R.string.capture_status_starting)
    CapturePhase.LISTENING -> {
        val seconds = (uiState.elapsedSeconds % 60).toString().padStart(2, '0')
        stringResource(R.string.capture_status_listening, "${uiState.elapsedSeconds / 60}:$seconds")
    }
    CapturePhase.FINISHING -> stringResource(R.string.capture_status_finishing)
}

/** Glows and moves with the voice while the microphone is open. Decorative: the status text says the same. */
@Composable
private fun VoiceHalo(isActive: Boolean, level: Float, size: Dp, modifier: Modifier = Modifier) {
    val animatedLevel by animateFloatAsState(if (isActive) level else 0f, label = "level")
    val glowAlpha by animateFloatAsState(if (isActive) 1f else 0.35f, label = "glow")
    val halo = MaterialTheme.brandColors.halo
    val barColor = MaterialTheme.colorScheme.primary
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .size(size * 1.08f)
                .scale(1f + animatedLevel * 0.08f)
                // Has no effect before Android 12, where the ring simply has a sharp edge.
                .blur(size * 0.08f, BlurredEdgeTreatment.Unbounded),
        ) {
            drawCircle(Brush.sweepGradient(halo), alpha = glowAlpha)
        }
        Box(
            modifier = Modifier
                .size(size)
                .background(MaterialTheme.colorScheme.background, CircleShape),
        )
        Canvas(modifier = Modifier.size(width = size * 0.28f, height = size * 0.43f)) {
            val barWidth = this.size.width * 0.2f
            val gap = (this.size.width - 3 * barWidth) / 2
            listOf(0.33f, 0.64f, 0.44f).forEachIndexed { index, restingHeight ->
                val height = this.size.height * restingHeight * (1f + animatedLevel * 0.5f)
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(index * (barWidth + gap), (this.size.height - height) / 2),
                    size = Size(barWidth, height),
                    cornerRadius = CornerRadius(barWidth / 2),
                )
            }
        }
    }
}

@Composable
private fun TranscriptField(
    text: String,
    onTextChange: (String) -> Unit,
    onFocus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val placeholder = stringResource(R.string.capture_placeholder)
    val style = MaterialTheme.typography.headlineSmall.copy(
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
    )
    BasicTextField(
        value = text,
        onValueChange = onTextChange,
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .onFocusChanged { if (it.isFocused) onFocus() }
            .semantics { contentDescription = placeholder },
        textStyle = style,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { innerTextField ->
            Box(contentAlignment = Alignment.TopCenter) {
                if (text.isEmpty()) {
                    Text(
                        text = placeholder,
                        modifier = Modifier.saidElsewhere(),
                        style = style,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                innerTextField()
            }
        },
    )
}

@Composable
private fun Hint(uiState: CaptureUiState, onOpenPermissions: () -> Unit) {
    val message = uiState.failure?.message ?: R.string.capture_edit_hint.takeIf { uiState.text.isNotEmpty() } ?: return
    Text(
        text = stringResource(message),
        modifier = Modifier
            .widthIn(max = 560.dp)
            .padding(top = 24.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    if (uiState.failure == SpeechFailure.NO_PERMISSION) {
        TextButton(onClick = onOpenPermissions) { Text(stringResource(R.string.capture_open_permissions)) }
    }
}

@Composable
private fun Controls(
    canConfirm: Boolean,
    isRecording: Boolean,
    onStart: () -> Unit,
    onFinish: () -> Unit,
    onClose: () -> Unit,
    onConfirm: () -> Unit,
) {
    Row(
        modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SideButton(
            icon = R.drawable.ic_close,
            label = R.string.action_cancel,
            onClick = onClose,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        )
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(MaterialTheme.brandColors.accent)
                .clickable(role = Role.Button, onClick = if (isRecording) onFinish else onStart),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(if (isRecording) R.drawable.ic_stop else R.drawable.ic_mic),
                contentDescription = stringResource(if (isRecording) R.string.capture_stop else R.string.capture_start),
                modifier = Modifier.size(34.dp),
                tint = Color.White,
            )
        }
        SideButton(
            icon = R.drawable.ic_check,
            label = R.string.action_confirm,
            onClick = onConfirm,
            enabled = canConfirm,
            containerColor = MaterialTheme.colorScheme.onBackground,
            contentColor = MaterialTheme.colorScheme.background,
        )
    }
}

@Composable
private fun SideButton(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean = true,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(56.dp),
        enabled = enabled,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label))
    }
}

@get:StringRes
private val SpeechFailure.message: Int
    get() = when (this) {
        SpeechFailure.NOTHING_HEARD -> R.string.capture_nothing_heard
        SpeechFailure.NO_CONNECTION -> R.string.capture_no_connection
        SpeechFailure.NO_PERMISSION -> R.string.capture_no_permission
        SpeechFailure.LANGUAGE_UNAVAILABLE -> R.string.capture_language_unavailable
        SpeechFailure.UNAVAILABLE -> R.string.capture_unavailable
        SpeechFailure.OTHER -> R.string.capture_failed
    }

@PreviewLightDark
@Composable
private fun CapturePreview() {
    WhtTheme {
        CaptureScreen(
            uiState = CaptureUiState(CapturePhase.LISTENING, "Yarın saat 10’da dişçi randevum var", 7, 0.5f),
            isTyping = false,
            textFocus = remember { FocusRequester() },
            onTextChange = {},
            onTextFocus = {},
            onStart = {},
            onFinish = {},
            onOpenPermissions = {},
            onClose = {},
            onConfirm = {},
        )
    }
}
