package com.m2redx.whtandroid.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.brandColors

/** A floating pill with a tab on either side of the microphone. */
@Composable
fun MainBottomBar(
    currentTab: MainTab,
    onTabClick: (MainTab) -> Unit,
    onCaptureClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            // Fades out the list that scrolls behind the bar.
            .background(Brush.verticalGradient(0f to background.copy(alpha = 0f), 0.7f to background))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .height(64.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 44.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainTab.entries.forEach { tab ->
                    TabButton(tab = tab, isSelected = tab == currentTab, onClick = { onTabClick(tab) })
                }
            }
        }
        CaptureButton(onClick = onCaptureClick, size = 76.dp, modifier = Modifier.padding(bottom = 8.dp))
    }
}

@Composable
private fun TabButton(tab: MainTab, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.brandColors
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (isSelected) colors.selectedTab else Color.Transparent)
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(tab.icon),
            contentDescription = stringResource(tab.label),
            tint = if (isSelected) colors.onSelectedTab else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun CaptureButton(onClick: () -> Unit, size: Dp, modifier: Modifier = Modifier) {
    val glow = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 16.dp, shape = CircleShape, ambientColor = glow, spotColor = glow)
            .background(MaterialTheme.brandColors.accent, CircleShape)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_mic),
            contentDescription = stringResource(R.string.capture_open),
            modifier = Modifier.size(size * 0.42f),
            tint = Color.White,
        )
    }
}
