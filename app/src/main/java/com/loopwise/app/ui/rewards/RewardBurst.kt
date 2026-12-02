package com.loopwise.app.ui.rewards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Wraps a completion control (a habit's check button, a task's checkbox). When [active] flips
 * from false to true it fires a particle burst in [color], a floating "+XP" label, a chime and
 * a haptic. A bonus drop ([multiplier] > 1) gets a bigger chime, a double buzz and a "x2"/"x3"
 * tag. The first value seen (and the first value after [resetKey] changes, e.g. switching
 * dates in the strip) is treated as the baseline, so scrolling or changing days never replays it.
 */
@Composable
fun RewardBurst(
    active: Boolean,
    color: Color,
    xp: Int,
    multiplier: Int,
    resetKey: Any?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val progress = remember(resetKey) { Animatable(1f) }
    var previous by remember(resetKey) { mutableStateOf(active) }
    val isBonus = multiplier > 1

    LaunchedEffect(active, resetKey) {
        val fire = active && !previous
        previous = active
        if (fire) {
            RewardFeedback.haptic(view, strong = isBonus)
            RewardFeedback.play(context, if (isBonus) RewardFeedback.Chime.BONUS else RewardFeedback.Chime.SMALL)
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 950, easing = FastOutSlowInEasing))
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        content()
        val p = progress.value
        if (p < 1f) {
            val particles = if (isBonus) 18 else 12
            Canvas(modifier = Modifier.matchParentSize()) {
                val travel = (if (isBonus) 46.dp else 32.dp).toPx() * p
                val alpha = (1f - p).coerceIn(0f, 1f)
                val baseRadius = size.minDimension / 2f
                repeat(particles) { i ->
                    val angle = (i * (360.0 / particles) + 12.0) * Math.PI / 180.0
                    val dist = baseRadius + travel * (if (i % 2 == 0) 1f else 0.7f)
                    val particleColor = if (isBonus && i % 3 == 0) Color(0xFFFFC107) else color
                    drawCircle(
                        color = particleColor.copy(alpha = alpha),
                        radius = 3.5.dp.toPx() * (1f - p * 0.5f),
                        center = center + Offset((cos(angle) * dist).toFloat(), (sin(angle) * dist).toFloat()),
                    )
                }
                drawCircle(
                    color = color.copy(alpha = alpha * 0.4f),
                    radius = baseRadius + travel * 0.8f,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            Box(modifier = Modifier.matchParentSize()) {
                Text(
                    text = if (isBonus) "+$xp XP  x$multiplier!" else "+$xp XP",
                    color = if (isBonus) Color(0xFFFFA000) else color,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .wrapContentSize(align = Alignment.Center, unbounded = true)
                        .offset(y = (-(22 + 26 * p)).dp)
                        .graphicsLayer { this.alpha = (1.6f - 1.6f * p).coerceIn(0f, 1f) },
                )
            }
        }
    }
}
