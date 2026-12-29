package com.m2redx.whtandroid.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CappedFontScale
import com.m2redx.whtandroid.core.designsystem.component.saidElsewhere
import com.m2redx.whtandroid.core.designsystem.theme.brandColors

/** A floating pill with tabs on either side of the microphone. */
@Composable
fun MainBottomBar(
    currentTab: MainTab,
    onTabClick: (MainTab) -> Unit,
    onCaptureClick: () -> Unit,
    onTypeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            // Lists go on behind the bar. Without this, screen readers mix the two and skip the tabs.
            .semantics {
                isTraversalGroup = true
                traversalIndex = 1f
            }
            // The list fades out above everything here, so nothing covers it.
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(background.copy(alpha = 0f), background), endY = 16.dp.toPx()))
            }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 12.dp),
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
                    .padding(horizontal = 12.dp)
                    // Said here, because the count would otherwise include the gap for the microphone.
                    .semantics { collectionInfo = CollectionInfo(rowCount = 1, columnCount = MainTab.entries.size) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val tabs = MainTab.entries
                val middle = (tabs.size + 1) / 2
                TabGroup(tabs.take(middle), currentTab, onTabClick, Modifier.weight(1f))
                Spacer(modifier = Modifier.width(CaptureButtonSize))
                TabGroup(tabs.drop(middle), currentTab, onTabClick, Modifier.weight(1f))
            }
        }
        CaptureButton(onClick = onCaptureClick, size = CaptureButtonSize, modifier = Modifier.padding(bottom = 8.dp))
        // Floats free of the bar and the microphone, at the right edge.
        Box(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .padding(bottom = 75.dp),
            contentAlignment = Alignment.CenterEnd,
        ) { TypeButton(onClick = onTypeClick) }
    }
}

@Composable
private fun TabGroup(
    tabs: List<MainTab>,
    currentTab: MainTab,
    onTabClick: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.SpaceEvenly) {
        tabs.forEach { tab ->
            TabButton(tab = tab, isSelected = tab == currentTab, onClick = { onTabClick(tab) })
        }
    }
}

@Composable
private fun TabButton(tab: MainTab, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.brandColors
    val color = if (isSelected) colors.onSelectedTab else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .height(52.dp)
            .widthIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (isSelected) colors.selectedTab else Color.Transparent)
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick)
            .semantics { collectionItemInfo = CollectionItemInfo(0, 1, columnIndex = tab.ordinal, columnSpan = 1) }
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(painter = painterResource(tab.icon), contentDescription = stringResource(tab.label), tint = color)
        if (isSelected) {
            CappedFontScale(MAX_LABEL_SCALE) {
                Text(
                    text = stringResource(tab.label),
                    // The icon already says it.
                    modifier = Modifier.clearAndSetSemantics {},
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    maxLines = 1,
                )
            }
        }
    }
}

/** The bar has a fixed height and width, which leaves no room for larger letters. */
private const val MAX_LABEL_SCALE = 1.15f

/** A small bubble for those who would rather not speak. */
@Composable
fun TypeButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.widget_type)
    ElevatedButton(
        onClick = onClick,
        modifier = modifier
            .height(38.dp)
            .semantics { contentDescription = description },
        shape = BubbleShape,
        colors = ButtonDefaults.elevatedButtonColors(
            containerColor = MaterialTheme.brandColors.bubble,
            contentColor = MaterialTheme.brandColors.onBubble,
        ),
        elevation = ButtonDefaults.elevatedButtonElevation(defaultElevation = 3.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
    ) {
        Icon(painterResource(R.drawable.ic_edit), contentDescription = null, modifier = Modifier.size(17.dp))
        CappedFontScale(MAX_LABEL_SCALE) {
            Text(
                text = stringResource(R.string.capture_type),
                modifier = Modifier
                    .padding(start = 6.dp)
                    .saidElsewhere(),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

private val BubbleShape = RoundedCornerShape(topStart = 19.dp, topEnd = 19.dp, bottomEnd = 5.dp, bottomStart = 19.dp)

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

private val CaptureButtonSize = 76.dp
