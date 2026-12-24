package com.m2redx.whtandroid.presentation.intro

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import kotlinx.coroutines.launch

/** @property picture drawn for how much of its animation has passed, from 0 to 1. */
private enum class IntroPage(
    @param:StringRes val title: Int,
    @param:StringRes val body: Int,
    val picture: @Composable (() -> Float) -> Unit,
) {
    DAY(R.string.intro_day_title, R.string.intro_day_body, { DayPicture(it) }),
    VOICE(R.string.intro_voice_title, R.string.intro_voice_body, { VoicePicture(it) }),
    HEALTH(R.string.intro_health_title, R.string.intro_health_body, { HealthPicture(it) }),
    REMINDERS(R.string.intro_reminders_title, R.string.intro_reminders_body, { ReminderPicture(it) }),
}

/** Tells in a few moving pictures what the app is for. */
@Composable
fun IntroScreen(onDone: () -> Unit, modifier: Modifier = Modifier) {
    val pagerState = rememberPagerState { IntroPage.entries.size }
    val scope = rememberCoroutineScope()
    val isLast = pagerState.targetPage == IntroPage.entries.lastIndex
    fun show(page: Int) = scope.launch { pagerState.animateScrollToPage(page) }

    BackHandler(enabled = pagerState.targetPage > 0) { show(pagerState.targetPage - 1) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .screenBackground()
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            if (!isLast) TextButton(onClick = onDone) { Text(stringResource(R.string.intro_skip)) }
        }
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { index ->
            Page(IntroPage.entries[index], isCurrent = pagerState.settledPage == index)
        }
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PageDots(pagerState.targetPage)
            Button(
                onClick = { if (isLast) onDone() else show(pagerState.targetPage + 1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Text(
                    text = stringResource(if (isLast) R.string.intro_start else R.string.intro_next),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun Page(page: IntroPage, isCurrent: Boolean) {
    // Plays once each time the page is reached, and jumps to the end when animations are turned off.
    val progress = remember { Animatable(0f) }
    LaunchedEffect(isCurrent) {
        progress.snapTo(0f)
        if (isCurrent) progress.animateTo(1f, tween(PLAYING_MILLIS, easing = LinearEasing))
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .heightIn(min = 300.dp)
                // The text below says the same.
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            page.picture { progress.value }
        }
        Text(
            text = stringResource(page.title),
            modifier = Modifier
                .padding(top = 12.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(page.body),
            modifier = Modifier.widthIn(max = 400.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PageDots(current: Int) {
    val description = stringResource(R.string.intro_page, current + 1, IntroPage.entries.size)
    Row(
        modifier = Modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IntroPage.entries.forEach { page ->
            val isCurrent = page.ordinal == current
            val width by animateDpAsState(if (isCurrent) 24.dp else 8.dp, label = "width")
            val color by animateColorAsState(
                if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                label = "color",
            )
            Box(
                Modifier
                    .size(width = width, height = 8.dp)
                    .background(color, CircleShape),
            )
        }
    }
}

private const val PLAYING_MILLIS = 2_800

@PreviewLightDark
@Composable
private fun IntroPreview() {
    WhtTheme { IntroScreen(onDone = {}) }
}
