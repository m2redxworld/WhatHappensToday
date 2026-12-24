package com.m2redx.whtandroid.presentation.intro

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.theme.brandColors
import kotlin.math.PI
import kotlin.math.sin

/** A place on the road: [x] and [y] of its middle, and when the road gets there. */
private class Stop(val x: Dp, val y: Dp, val at: Float, @param:DrawableRes val icon: Int, val color: Color)

// The colours of the app icon.
private val Pink = Color(0xFFFF7A93)
private val Teal = Color(0xFF3FD0BC)
private val Amber = Color(0xFFFFC24D)

private val Stops = listOf(
    Stop(210.dp, 200.dp, 0.25f, R.drawable.ic_health, Pink),
    Stop(75.dp, 125.dp, 0.5f, R.drawable.ic_food, Teal),
    Stop(205.dp, 45.dp, 0.75f, R.drawable.ic_event, Amber),
)

/** The road of the app icon, drawn past everything on the way. */
@Composable
internal fun DayPicture(progress: () -> Float) {
    val roadColor = MaterialTheme.colorScheme.secondaryContainer
    val lineColor = MaterialTheme.colorScheme.primary
    Box(Modifier.size(width = 280.dp, height = 280.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            fun x(value: Dp) = value.toPx()
            val road = Path().apply {
                moveTo(x(60.dp), x(270.dp))
                cubicTo(x(60.dp), x(225.dp), x(210.dp), x(260.dp), x(210.dp), x(200.dp))
                cubicTo(x(210.dp), x(145.dp), x(75.dp), x(180.dp), x(75.dp), x(125.dp))
                cubicTo(x(75.dp), x(70.dp), x(130.dp), x(45.dp), x(205.dp), x(45.dp))
            }
            val measure = PathMeasure().apply { setPath(road, forceClosed = false) }
            val drawn = Path()
            measure.getSegment(0f, measure.length * phase(progress(), 0f, 0.75f), drawn, startWithMoveTo = true)
            drawPath(drawn, roadColor, style = Stroke(26.dp.toPx(), cap = StrokeCap.Round))
            drawPath(drawn, lineColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        }
        Stops.forEach { stop ->
            Box(
                modifier = Modifier
                    .offset(stop.x - 32.dp, stop.y - 32.dp)
                    .size(64.dp)
                    .appear(progress, stop.at, stop.at + 0.2f)
                    .background(stop.color, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(stop.icon), null, Modifier.size(30.dp), tint = Color(0xFF1F1530))
            }
        }
    }
}

/** A sentence is spoken and becomes the title of a plan. */
@Composable
internal fun VoicePicture(progress: () -> Float) {
    val sentence = stringResource(R.string.intro_voice_sentence)
    val heard by remember(sentence) { derivedStateOf { (sentence.length * linear(progress(), 0.1f, 0.6f)).toInt() } }
    val turn by rememberInfiniteTransition(label = "halo").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6_000, easing = LinearEasing)),
        label = "turn",
    )
    val halo = MaterialTheme.brandColors.halo
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = turn },
            ) {
                val width = 8.dp.toPx()
                drawCircle(Brush.sweepGradient(halo), radius = (size.minDimension - width) / 2, style = Stroke(width))
            }
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .graphicsLayer {
                        // Moves with the voice for as long as it is heard.
                        val voice = linear(progress(), 0.1f, 0.6f)
                        val louder = 1f + 0.07f * sin(voice * 10 * PI.toFloat())
                        scaleX = louder
                        scaleY = louder
                    }
                    .background(MaterialTheme.brandColors.accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_mic), null, Modifier.size(40.dp), tint = Color.White)
            }
        }
        Text(
            text = sentence.take(heard),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        PlanCard(
            icon = R.drawable.ic_event,
            color = Amber,
            title = stringResource(R.string.intro_voice_plan),
            body = stringResource(R.string.intro_voice_plan_body),
            modifier = Modifier.appear(progress, 0.68f, 0.9f),
        )
    }
}

/** A week of steps grows, next to what was eaten. */
@Composable
internal fun HealthPicture(progress: () -> Float) {
    val accent = MaterialTheme.brandColors.accent
    val macros = MaterialTheme.brandColors.macros
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PictureCard {
            IconCircle(R.drawable.ic_health, Pink)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(92.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                WeekHeights.forEachIndexed { index, height ->
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(height)
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                scaleY = phase(progress(), index * 0.06f, index * 0.06f + 0.3f)
                            }
                            .background(accent, RoundedCornerShape(6.dp)),
                    )
                }
            }
        }
        PictureCard {
            IconCircle(R.drawable.ic_food, Teal)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(104.dp)) {
                    val stroke = Stroke(16.dp.toPx())
                    val shown = 360f * phase(progress(), 0.45f, 0.95f)
                    var start = 0f
                    macros.zip(MacroParts).forEach { (color, part) ->
                        val sweep = (shown - start).coerceIn(0f, part * 360f - GAP_DEGREES)
                        drawArc(
                            color = color,
                            startAngle = start - 90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(stroke.width / 2, stroke.width / 2),
                            size = Size(size.width - stroke.width, size.height - stroke.width),
                            style = stroke,
                        )
                        start += part * 360f
                    }
                }
            }
        }
    }
}

/** Two reminders arrive; the first one rings. */
@Composable
internal fun ReminderPicture(progress: () -> Float) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .graphicsLayer {
                    val ringing = linear(progress(), 0.15f, 0.75f)
                    // Fades out, so that it does not stop with a jerk.
                    rotationZ = 14f * (1 - ringing) * sin(ringing * 16 * PI.toFloat())
                }
                .background(MaterialTheme.brandColors.accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_alarm), null, Modifier.size(52.dp), tint = Color.White)
        }
        PlanCard(
            icon = R.drawable.ic_check,
            color = Amber,
            title = stringResource(R.string.intro_reminder_vitamin),
            body = stringResource(R.string.intro_reminder_vitamin_body),
            modifier = Modifier.appear(progress, 0.1f, 0.3f),
        )
        PlanCard(
            icon = R.drawable.ic_food,
            color = Teal,
            title = stringResource(R.string.intro_reminder_pet),
            body = stringResource(R.string.intro_reminder_pet_body),
            modifier = Modifier.appear(progress, 0.5f, 0.7f),
        )
    }
}

@Composable
private fun PlanCard(@DrawableRes icon: Int, color: Color, title: String, body: String, modifier: Modifier = Modifier) =
    PictureCard(modifier) {
        IconCircle(icon, color)
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

@Composable
private fun PictureCard(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) = Row(
    modifier = modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.large)
        .padding(16.dp),
    horizontalArrangement = Arrangement.spacedBy(14.dp),
    verticalAlignment = Alignment.CenterVertically,
    content = content,
)

@Composable
private fun IconCircle(@DrawableRes icon: Int, color: Color) = Box(
    modifier = Modifier
        .size(44.dp)
        .background(color, CircleShape),
    contentAlignment = Alignment.Center,
) {
    Icon(painterResource(icon), null, Modifier.size(22.dp), tint = Color(0xFF1F1530))
}

/** Pops up between two moments of the animation. */
private fun Modifier.appear(progress: () -> Float, from: Float, to: Float) = graphicsLayer {
    val shown = phase(progress(), from, to, EaseOutBack)
    alpha = shown.coerceIn(0f, 1f)
    scaleX = 0.6f + 0.4f * shown
    scaleY = scaleX
}

/** How far the part from [from] to [to] is. */
private fun phase(progress: Float, from: Float, to: Float, easing: Easing = EaseOutCubic) =
    easing.transform(linear(progress, from, to))

private fun linear(progress: Float, from: Float, to: Float) = ((progress - from) / (to - from)).coerceIn(0f, 1f)

private val WeekHeights = listOf(0.45f, 0.7f, 0.55f, 0.85f, 0.6f, 1f, 0.75f)
private val MacroParts = listOf(0.5f, 0.28f, 0.22f)
private const val GAP_DEGREES = 5f
