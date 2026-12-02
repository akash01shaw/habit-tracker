package com.loopwise.app.ui.today.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.loopwise.app.ui.rewards.LevelProgress

private val RiskColor = Color(0xFFE65100)

/**
 * The top of Today: one big ring for "how much of today is done", the day streak, and the
 * level/XP bar. The status line under the streak turns into a warning when the streak is
 * alive but nothing's been done yet today, and the fix (any row below) is on the same screen.
 */
@Composable
fun TodayHero(
    done: Int,
    total: Int,
    streak: Int,
    streakAtRisk: Boolean,
    isToday: Boolean,
    level: LevelProgress,
    accent: Color,
    onOpenRewards: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fraction = if (total == 0) 0f else done.toFloat() / total
    val animated by animateFloatAsState(targetValue = fraction, animationSpec = tween(700), label = "dayRing")
    val perfect = total > 0 && done == total

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(accent.copy(alpha = 0.12f))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                val trackColor = accent.copy(alpha = 0.18f)
                val ringColor = if (perfect) Color(0xFFFFB300) else accent
                Canvas(modifier = Modifier.size(92.dp)) {
                    val stroke = 11.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(trackColor, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                    drawArc(
                        ringColor, -90f, 360f * animated, false, Offset(inset, inset), arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (perfect) {
                        Icon(Icons.Filled.Star, contentDescription = "Perfect day", tint = ringColor, modifier = Modifier.size(30.dp))
                    } else {
                        Text(
                            "$done/$total",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent,
                        )
                        Text(
                            if (isToday) "today" else "done",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).padding(start = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = when {
                            streakAtRisk -> RiskColor
                            streak > 0 -> Color(0xFFFF6D00)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        if (streak > 0) "$streak-day streak" else "No streak yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
                Text(
                    statusLine(done, total, streak, streakAtRisk, isToday),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (streakAtRisk) RiskColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (streakAtRisk) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenRewards)
                .padding(vertical = 4.dp),
        ) {
            Text(
                "Lv ${level.level}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                LinearProgressIndicator(
                    progress = { level.fraction },
                    color = accent,
                    trackColor = accent.copy(alpha = 0.18f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                )
                Text(
                    "${level.xpIntoLevel} / ${level.xpNeededForLevel} XP to level ${level.level + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = "Rewards", tint = accent)
        }
    }
}

private fun statusLine(done: Int, total: Int, streak: Int, atRisk: Boolean, isToday: Boolean): String = when {
    total > 0 && done == total -> "Perfect day. Everything's done."
    atRisk -> "Streak at risk: finish 1 thing below to keep your $streak days."
    !isToday -> "${total - done} of $total left on this day."
    total == 0 -> "Add a habit or to-do to get going."
    streak == 0 && done == 0 -> "Finish 1 thing below to start a streak."
    else -> "${total - done} left for a perfect day."
}
