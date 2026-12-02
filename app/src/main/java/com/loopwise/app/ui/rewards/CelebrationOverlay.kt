package com.loopwise.app.ui.rewards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.loopwise.app.ui.theme.ThemeSkin
import kotlin.random.Random

/** One big moment worth stopping for. Shown one at a time, each only once. */
sealed class Celebration {
    data class PerfectDay(val streak: Int) : Celebration()
    data class StreakMilestone(val days: Int) : Celebration()
    data class LevelUp(val level: Int, val unlocked: List<ThemeSkin>) : Celebration()
}

private val ConfettiColors = listOf(
    Color(0xFFFF5252), Color(0xFFFFC107), Color(0xFF4CAF50), Color(0xFF2196F3),
    Color(0xFFE040FB), Color(0xFFFF9800), Color(0xFF00BCD4),
)

private data class ConfettiPiece(
    val x: Float,
    val delay: Float,
    val speed: Float,
    val drift: Float,
    val spin: Float,
    val color: Color,
    val w: Float,
    val h: Float,
)

/**
 * Full-screen confetti with a card in the middle. [onTryTheme] is offered on a level-up
 * that unlocked a theme, so the reward can be used straight away.
 */
@Composable
fun CelebrationOverlay(
    celebration: Celebration,
    accent: Color,
    onDismiss: () -> Unit,
    onTryTheme: (ThemeSkin) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val fall = remember(celebration) { Animatable(0f) }
    val pop = remember(celebration) { Animatable(0.6f) }
    val pieces = remember(celebration) {
        val rnd = Random(celebration.hashCode())
        List(90) {
            ConfettiPiece(
                x = rnd.nextFloat(),
                delay = rnd.nextFloat() * 0.35f,
                speed = 0.7f + rnd.nextFloat() * 0.6f,
                drift = (rnd.nextFloat() - 0.5f) * 0.25f,
                spin = rnd.nextFloat() * 720f,
                color = ConfettiColors[rnd.nextInt(ConfettiColors.size)],
                w = 6f + rnd.nextFloat() * 6f,
                h = 10f + rnd.nextFloat() * 8f,
            )
        }
    }

    LaunchedEffect(celebration) {
        RewardFeedback.haptic(view, strong = true)
        RewardFeedback.play(context, RewardFeedback.Chime.FANFARE)
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    LaunchedEffect(celebration) {
        fall.animateTo(1f, tween(durationMillis = 3200, easing = LinearEasing))
    }

    val (icon, title, subtitle) = when (celebration) {
        is Celebration.PerfectDay -> Triple(
            Icons.Filled.Star,
            "Perfect day!",
            "Every habit done. +${XpRules.PERFECT_DAY} XP" +
                if (celebration.streak > 1) "\nThat's ${celebration.streak} days in a row." else "",
        )
        is Celebration.StreakMilestone -> Triple(
            Icons.Filled.LocalFireDepartment,
            "${celebration.days}-day streak!",
            "+${XpRules.milestoneBonus(celebration.days)} XP bonus." +
                (nextMilestoneAfter(celebration.days)?.let { "\nNext milestone: $it days." } ?: ""),
        )
        is Celebration.LevelUp -> Triple(
            Icons.Filled.EmojiEvents,
            "Level ${celebration.level}!",
            if (celebration.unlocked.isEmpty()) "You're getting stronger every day."
            else "New theme unlocked: ${celebration.unlocked.joinToString { it.displayName }}",
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = fall.value
                pieces.forEach { piece ->
                    val local = ((t - piece.delay) / (1f - piece.delay)).coerceIn(0f, 1f)
                    if (local <= 0f) return@forEach
                    val y = -40f + local * piece.speed * (size.height + 80f)
                    val x = (piece.x + piece.drift * local) * size.width
                    rotate(degrees = piece.spin * local, pivot = Offset(x, y)) {
                        drawRect(
                            color = piece.color.copy(alpha = (1.2f - local).coerceIn(0f, 1f)),
                            topLeft = Offset(x - piece.w / 2, y - piece.h / 2),
                            size = Size(piece.w * density / 2f, piece.h * density / 2f),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .padding(32.dp)
                    .scale(pop.value)
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    // Absorb taps on the card so only the backdrop dismisses.
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                    .padding(horizontal = 28.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(52.dp))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    textAlign = TextAlign.Center,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val unlocked = (celebration as? Celebration.LevelUp)?.unlocked?.lastOrNull()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    if (unlocked != null) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Later") }
                        Button(
                            onClick = { onTryTheme(unlocked); onDismiss() },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Try it", modifier = Modifier.padding(start = 6.dp))
                        }
                    } else {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Keep going") }
                    }
                }
            }
        }
    }
}
