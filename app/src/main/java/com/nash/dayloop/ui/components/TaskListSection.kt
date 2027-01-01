package com.nash.dayloop.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskPriority
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.PineGreen
import com.nash.dayloop.ui.theme.rememberReducedMotion

@Composable
fun TaskListSection(
    incompleteTasks: List<TaskItem>,
    completedTasks: List<TaskItem>,
    showCompleted: Boolean,
    onToggleTask: (String) -> Unit,
    onToggleCompletedVisibility: () -> Unit,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Your tasks",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                AnimatedContent(
                    targetState = "${incompleteTasks.size} left",
                    transitionSpec = {
                        fadeIn(DayloopMotion.fastSpec(reducedMotion)) togetherWith
                            fadeOut(DayloopMotion.fastSpec(reducedMotion))
                    },
                    label = "home_remaining_count"
                ) { countLabel ->
                    Text(
                        text = countLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textSecondary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onViewAllClick)
                    .height(44.dp)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "View all",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.brandPrimaryText
                )
            }
        }

        AnimatedContent(
            targetState = incompleteTasks.isEmpty(),
            transitionSpec = {
                fadeIn(DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion)) togetherWith
                    fadeOut(DayloopMotion.fastSpec(reducedMotion))
            },
            label = "home_task_list_state"
        ) { isEmpty ->
            if (isEmpty) {
                Row(
                    modifier = Modifier.padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (completedTasks.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(colors.brandPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = DayloopIcons.Check,
                                contentDescription = null,
                                tint = if (colors.isDark) PineGreen else Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (completedTasks.isEmpty()) {
                                "Nothing on your list yet"
                            } else {
                                "All active tasks completed"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        if (completedTasks.isEmpty()) {
                            Text(
                                text = "Add a task to get started.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    incompleteTasks.forEachIndexed { index, task ->
                        TaskRowItem(
                            task = task,
                            reducedMotion = reducedMotion,
                            onToggle = { onToggleTask(task.id) }
                        )
                        if (index < incompleteTasks.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 88.dp, end = 16.dp),
                                thickness = 1.dp,
                                color = colors.divider
                            )
                        }
                    }
                }
            }
        }

        if (completedTasks.isNotEmpty()) {
            val chevronRotation by animateFloatAsState(
                targetValue = if (showCompleted) 180f else 0f,
                animationSpec = DayloopMotion.fastSpec(reducedMotion),
                label = "completed_chevron"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleCompletedVisibility)
                    .height(48.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Completed (${completedTasks.size})",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.textSecondary
                )

                Icon(
                    imageVector = DayloopIcons.ChevronDown,
                    contentDescription = if (showCompleted) "Hide completed tasks" else "Show completed tasks",
                    tint = colors.textSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(visible = showCompleted) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    completedTasks.forEachIndexed { index, task ->
                        TaskRowItem(
                            task = task,
                            reducedMotion = reducedMotion,
                            onToggle = { onToggleTask(task.id) }
                        )
                        if (index < completedTasks.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 88.dp, end = 16.dp),
                                thickness = 1.dp,
                                color = colors.divider
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskRowItem(
    task: TaskItem,
    reducedMotion: Boolean,
    onToggle: () -> Unit
) {
    val colors = DayloopTheme.colors
    val timeFormat = LocalDayloopUserPreferences.current.timeFormat

    val priorityColor = when (task.priority) {
        TaskPriority.URGENT -> colors.priorityUrgent
        TaskPriority.HIGH -> colors.priorityHigh
        TaskPriority.MEDIUM -> colors.priorityMedium
        TaskPriority.LOW -> colors.priorityLow
    }
    val priorityTextColor = when (task.priority) {
        TaskPriority.URGENT -> colors.priorityUrgentContent
        TaskPriority.HIGH -> colors.priorityHighContent
        TaskPriority.MEDIUM -> colors.priorityMediumContent
        TaskPriority.LOW -> colors.priorityLowContent
    }
    val timeLabel = task.scheduledTime?.let {
        DayloopDateTimeFormatter.formatTime(it, timeFormat)
    } ?: "No time"

    val checkFill by animateColorAsState(
        targetValue = if (task.isCompleted) colors.brandPrimary else Color.Transparent,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "task_check_fill"
    )
    val checkBorder by animateColorAsState(
        targetValue = if (task.isCompleted) colors.brandPrimary else colors.borderSubtle,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "task_check_border"
    )
    val titleColor by animateColorAsState(
        targetValue = if (task.isCompleted) colors.textSecondary else colors.textPrimary,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "home_task_title_color"
    )
    val rowAlpha by animateFloatAsState(
        targetValue = if (task.isCompleted) 0.72f else 1f,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "home_task_alpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle, role = Role.Checkbox)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
            .semantics {
                contentDescription = "${task.title}, $timeLabel, ${task.durationMinutes} minutes, ${task.priority.label} priority, " +
                    if (task.isCompleted) "completed" else "incomplete"
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.width(58.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${task.durationMinutes}m",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textSecondary,
                maxLines = 1
            )
        }

        Box(
            modifier = Modifier
                .width(3.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    if (task.isCompleted) colors.brandSage.copy(alpha = 0.65f)
                    else priorityColor
                )
        )

        Spacer(modifier = Modifier.width(11.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer { alpha = rowAlpha },
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (task.isCompleted) FontWeight.Normal else FontWeight.SemiBold,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = if (task.isCompleted) "Done" else "${task.priority.label} priority",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (!task.isCompleted && task.priority.rank >= TaskPriority.HIGH.rank) {
                        FontWeight.SemiBold
                    } else {
                        FontWeight.Medium
                    }
                ),
                color = if (task.isCompleted) colors.brandPrimaryText else priorityTextColor,
                maxLines = 1
            )
        }

        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(checkFill)
                    .border(width = 1.8.dp, color = checkBorder, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = task.isCompleted,
                    enter = fadeIn(DayloopMotion.fastSpec(reducedMotion)) + scaleIn(DayloopMotion.fastSpec(reducedMotion), initialScale = 0.6f),
                    exit = fadeOut(DayloopMotion.fastSpec(reducedMotion)) + scaleOut(DayloopMotion.fastSpec(reducedMotion), targetScale = 0.6f)
                ) {
                    Icon(
                        imageVector = DayloopIcons.Check,
                        contentDescription = null,
                        tint = if (colors.isDark) PineGreen else Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
