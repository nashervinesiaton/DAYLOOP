package com.nash.dayloop.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion

@Composable
fun DailyProgressSection(
    completedCount: Int,
    totalCount: Int,
    remainingMinutes: Int,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val targetFraction = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction.coerceIn(0f, 1f),
        animationSpec = DayloopMotion.spec(
            durationMillis = DayloopMotion.ProgressDuration,
            reducedMotion = reducedMotion
        ),
        label = "daily_progress_arc"
    )
    val percentage = (animatedFraction * 100f).toInt()
    val remainingCount = (totalCount - completedCount).coerceAtLeast(0)

    val message = when {
        totalCount == 0 -> "Add a task to begin."
        completedCount == totalCount -> "All done for today."
        targetFraction >= 0.75f -> "Almost there. Finish strong!"
        targetFraction >= 0.4f -> "Solid momentum. Keep it up!"
        completedCount > 0 -> "Good start. One task at a time."
        else -> "Pick a small win to begin."
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceSecondary
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier.size(68.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(68.dp)) {
                    val strokeWidth = 7.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = colors.progressTrack,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    if (animatedFraction > 0f) {
                        drawArc(
                            color = colors.progressIndicator,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedFraction,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }

                Text(
                    text = "$percentage%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AnimatedContent(
                        targetState = completedCount,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(DayloopMotion.fastSpec(true)) togetherWith
                                    fadeOut(DayloopMotion.fastSpec(true))
                            } else {
                                (fadeIn(DayloopMotion.fastSpec()) + slideInVertically { it / 2 }) togetherWith
                                    (fadeOut(DayloopMotion.fastSpec()) + slideOutVertically { -it / 2 })
                            }
                        },
                        label = "completed_count_roll"
                    ) { count ->
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.brandPrimaryText
                        )
                    }
                    Text(
                        text = "/ $totalCount tasks completed",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }

                AnimatedContent(
                    targetState = message,
                    transitionSpec = {
                        fadeIn(DayloopMotion.fastSpec(reducedMotion)) togetherWith
                            fadeOut(DayloopMotion.fastSpec(reducedMotion))
                    },
                    label = "progress_message_fade"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary.copy(alpha = 0.88f)
                    )
                }

                Text(
                    text = if (remainingCount == 0) "No tasks remaining" else "$remainingMinutes min remaining today",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.textSecondary
                )
            }
        }
    }
}
