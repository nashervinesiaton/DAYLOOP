package com.nash.dayloop.ui.flow

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.tasks.containerColor
import com.nash.dayloop.ui.tasks.textColor
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.ForestGreen
import com.nash.dayloop.ui.theme.PineGreen
import com.nash.dayloop.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay

@Composable
fun FocusSessionDialog(
    task: TaskItem,
    sessionMinutes: Int,
    onCompleteTask: (String, Int?) -> Unit,
    onToggleSubtask: (String, String) -> Unit,
    onFinishSession: () -> Unit
) {
    Dialog(
        onDismissRequest = onFinishSession,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        FocusSessionContent(
            task = task,
            sessionMinutes = sessionMinutes,
            onCompleteTask = onCompleteTask,
            onToggleSubtask = onToggleSubtask,
            onFinishSession = onFinishSession
        )
    }
}

private fun formatFocusDuration(elapsedSeconds: Int): String {
    val minutes = elapsedSeconds / 60
    val seconds = elapsedSeconds % 60
    return when {
        minutes == 0 -> "$seconds sec"
        seconds == 0 -> "$minutes min"
        else -> "$minutes min $seconds sec"
    }
}

@Composable
private fun FocusSessionContent(
    task: TaskItem,
    sessionMinutes: Int,
    onCompleteTask: (String, Int?) -> Unit,
    onToggleSubtask: (String, String) -> Unit,
    onFinishSession: () -> Unit
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()

    val totalSeconds = remember(sessionMinutes) { (sessionMinutes * 60).coerceAtLeast(60) }
    var secondsRemaining by remember { mutableIntStateOf(totalSeconds) }
    var isRunning by remember { mutableStateOf(true) }
    var hasCompletedTask by remember(task.id) { mutableStateOf(task.isCompleted) }

    // Countdown Timer Loop
    LaunchedEffect(isRunning, secondsRemaining) {
        if (isRunning && secondsRemaining > 0) {
            delay(1000L)
            secondsRemaining -= 1
        }
    }

    val targetProgress = (secondsRemaining.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "focus_timer_progress"
    )
    val elapsedSeconds = (totalSeconds - secondsRemaining).coerceIn(0, totalSeconds)
    val actualDurationMinutes = elapsedSeconds
        .takeIf { it > 0 }
        ?.let { (it / 60).coerceAtLeast(1) }
    val focusedDuration = formatFocusDuration(elapsedSeconds)
    val minutes = secondsRemaining / 60
    val seconds = secondsRemaining % 60
    val timeFormatted = String.format(java.util.Locale.getDefault(), "%02d:%02d", minutes, seconds)
    val isTimerComplete = secondsRemaining == 0
    val isCompletionState = isTimerComplete || hasCompletedTask
    val displayState = when {
        hasCompletedTask -> "task-complete"
        isTimerComplete -> "block-complete"
        isRunning -> "running"
        else -> "paused"
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = colors.surfaceTinted
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.brandPrimary)
                        )
                        Text(
                            text = when {
                                hasCompletedTask -> "Task complete"
                                isTimerComplete -> "Block complete"
                                isRunning -> "Focus session"
                                else -> "Session paused"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.brandPrimaryText
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceSecondary)
                        .clickable(onClick = onFinishSession)
                        .semantics { contentDescription = "End focus session" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = DayloopIcons.Close,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Focus Task Info
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = task.priority.containerColor()
                ) {
                    Text(
                        text = "${task.priority.label} priority • ${task.category}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = task.priority.textColor(),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = task.title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    ),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }

            // Interactive Circular Countdown Timer
            Box(
                modifier = Modifier
                    .size(244.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceSecondary.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = colors.surfaceSecondary
                val progressColor = colors.brandPrimary

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidthPx = 12.dp.toPx()
                    // Track circle
                    drawCircle(
                        color = trackColor,
                        style = Stroke(width = strokeWidthPx)
                    )
                    // Progress arc
                    drawArc(
                        color = progressColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AnimatedContent(
                        targetState = displayState,
                        transitionSpec = {
                            fadeIn(DayloopMotion.fastSpec(reducedMotion)) togetherWith
                                fadeOut(DayloopMotion.fastSpec(reducedMotion))
                        },
                        label = "focus_timer_complete_state"
                    ) { complete ->
                        val isCompleteState = complete == "task-complete" ||
                            complete == "block-complete"
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = when (complete) {
                                    "task-complete" -> focusedDuration
                                    "block-complete" -> "00:00"
                                    else -> timeFormatted
                                },
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 48.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textPrimary
                            )

                            Text(
                                text = when {
                                    complete == "task-complete" -> "Task completed"
                                    complete == "block-complete" -> "Focus block complete"
                                    complete == "running" -> "Focusing"
                                    else -> "Paused"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (isCompleteState) colors.brandPrimaryText else colors.textSecondary
                            )
                            Text(
                                text = if (isCompleteState) {
                                    "$focusedDuration focused"
                                } else {
                                    "$focusedDuration of $sessionMinutes min"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            if (!isCompletionState) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            secondsRemaining = totalSeconds
                            isRunning = false
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }

                    Button(
                        onClick = { isRunning = !isRunning },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForestGreen,
                            contentColor = if (colors.isDark) PineGreen else Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Text(
                            text = when {
                                isRunning -> "Pause session"
                                elapsedSeconds > 0 -> "Resume session"
                                else -> "Start session"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            // Optional Subtasks Checklist inside Focus Session
            if (task.subtasks.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceSecondary
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Subtasks (${task.completedSubtaskCount}/${task.subtasks.size})",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary
                        )

                        task.subtasks.forEach { sub ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleSubtask(task.id, sub.id) }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(if (sub.isCompleted) colors.brandPrimary else Color.Transparent)
                                        .then(
                                            if (!sub.isCompleted) {
                                                Modifier.background(colors.borderSubtle)
                                            } else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (sub.isCompleted) {
                                        Icon(
                                            imageVector = DayloopIcons.Check,
                                            contentDescription = null,
                                            tint = if (colors.isDark) PineGreen else Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = sub.title,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (sub.isCompleted) colors.textSecondary else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Actions: Mark Completed & Finish Session
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (hasCompletedTask) {
                    Button(
                        onClick = onFinishSession,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForestGreen,
                            contentColor = if (colors.isDark) PineGreen else Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            onCompleteTask(task.id, actualDurationMinutes)
                            isRunning = false
                            hasCompletedTask = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForestGreen,
                            contentColor = if (colors.isDark) PineGreen else Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = DayloopIcons.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Mark task completed",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onFinishSession,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "End focus session",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}
