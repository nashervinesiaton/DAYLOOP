package com.nash.dayloop.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun DailyProgressSection(
    completedCount: Int,
    totalCount: Int,
    remainingMinutes: Int,
    milestonePercent: Int = 0,
    milestoneEventId: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    var activeMilestone by remember { mutableIntStateOf(0) }
    var showMilestone by remember { mutableStateOf(false) }
    LaunchedEffect(milestoneEventId, milestonePercent) {
        if (milestoneEventId <= 0 || milestonePercent <= 0) {
            showMilestone = false
            return@LaunchedEffect
        }
        activeMilestone = milestonePercent
        showMilestone = true
        delay(1_800)
        showMilestone = false
    }

    val safeTotal = totalCount.coerceAtLeast(0)
    val safeCompleted = completedCount.coerceIn(0, safeTotal)
    val targetFraction = if (safeTotal == 0) 0f else safeCompleted.toFloat() / safeTotal
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = DayloopMotion.spec(
            durationMillis = DayloopMotion.ProgressDuration,
            reducedMotion = reducedMotion
        ),
        label = "daily_progress_ring"
    )
    val targetPercentage = (targetFraction * 100).roundToInt()
    val animatedPercentage by animateIntAsState(
        targetValue = targetPercentage,
        animationSpec = DayloopMotion.spec(
            durationMillis = DayloopMotion.ProgressDuration,
            reducedMotion = reducedMotion
        ),
        label = "daily_progress_percentage"
    )
    val remainingCount = (safeTotal - safeCompleted).coerceAtLeast(0)
    val ringScale by animateFloatAsState(
        targetValue = if (showMilestone && activeMilestone == 100) 1.04f else 1f,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "daily_progress_completion_scale"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        ProgressLoop(
            percentage = animatedPercentage,
            progress = animatedFraction,
            modifier = Modifier
                .size(112.dp)
                .graphicsLayer {
                    scaleX = ringScale
                    scaleY = ringScale
                }
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Your progress",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.textSecondary
                )
                AnimatedVisibility(
                    visible = showMilestone,
                    enter = fadeIn(DayloopMotion.fastSpec(reducedMotion)) +
                        scaleIn(DayloopMotion.fastSpec(reducedMotion), initialScale = 0.94f),
                    exit = fadeOut(DayloopMotion.fastSpec(reducedMotion)) +
                        scaleOut(DayloopMotion.fastSpec(reducedMotion), targetScale = 0.94f)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.surfaceTinted)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (activeMilestone == 100) {
                            Icon(
                                imageVector = DayloopIcons.Check,
                                contentDescription = null,
                                tint = colors.brandPrimaryText,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = if (activeMilestone == 100) {
                                "Today complete"
                            } else {
                                "$activeMilestone% milestone"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.brandPrimaryText,
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = if (safeTotal == 0) "No tasks scheduled today" else "$safeCompleted of $safeTotal",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textPrimary
            )
            Text(
                text = if (safeTotal == 0) "Add a task to start your daily progress" else "tasks complete",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "$remainingCount",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.brandPrimaryText
                    )
                    Text(
                        text = "left",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
                Spacer(
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .size(width = 1.dp, height = 28.dp)
                        .background(colors.divider)
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "$remainingMinutes min",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "planned",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressLoop(
    percentage: Int,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    Box(
        modifier = modifier.semantics {
            contentDescription = "$percentage percent of tasks complete"
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(104.dp)) {
            val strokeWidth = 7.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val arcTopLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
            val arcSize = Size(diameter, diameter)
            val startAngle = 135f
            val sweep = 270f
            drawArc(
                color = colors.progressTrack,
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = colors.brandPrimary,
                startAngle = startAngle,
                sweepAngle = sweep * progress,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            if (progress > 0f) {
                val angle = Math.toRadians((startAngle + sweep * progress).toDouble())
                val radius = diameter / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = colors.accentYellow,
                    radius = 4.dp.toPx(),
                    center = Offset(
                        x = center.x + radius * cos(angle).toFloat(),
                        y = center.y + radius * sin(angle).toFloat()
                    )
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Text(
                text = "$percentage%",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.brandPrimaryText
            )
            Text(
                text = "done",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
    }
}
