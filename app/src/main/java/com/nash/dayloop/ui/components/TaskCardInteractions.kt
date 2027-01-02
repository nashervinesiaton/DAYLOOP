package com.nash.dayloop.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.onSizeChanged
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun TaskCardSwipeContainer(
    task: TaskItem,
    onComplete: () -> Unit,
    onReschedule: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var offset by remember(task.id) { mutableFloatStateOf(0f) }
    var widthPx by remember(task.id) { mutableFloatStateOf(0f) }
    val minimumSwipe = with(density) { 88.dp.toPx() }
    val maximumSwipe = (widthPx * 0.72f).coerceAtLeast(minimumSwipe)
    val threshold = (widthPx * 0.42f).coerceIn(minimumSwipe, with(density) { 164.dp.toPx() })
    val progress = (abs(offset) / threshold.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val dragState = rememberDraggableState { delta ->
        offset = (offset + delta).coerceIn(-maximumSwipe, maximumSwipe)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { widthPx = it.width.toFloat() }
            .clip(RoundedCornerShape(18.dp))
            .semantics {
                if (!task.isCompleted) {
                    customActions = listOf(
                        CustomAccessibilityAction("Complete ${task.title}") {
                            onComplete()
                            true
                        },
                        CustomAccessibilityAction("Reschedule ${task.title}") {
                            onReschedule()
                            true
                        }
                    )
                }
            }
    ) {
        val isCompleting = offset > 0f
        val swipeColor = if (isCompleting) colors.brandPrimary else colors.priorityHigh
        val swipeContent = if (isCompleting) colors.brandPrimaryText else colors.priorityHighContent
        Row(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    drawRect(colors.surfacePrimary)
                    val revealWidth = abs(offset).coerceAtMost(size.width)
                    if (revealWidth > 0f) {
                        drawRect(
                            color = swipeColor.copy(alpha = 0.16f * progress),
                            topLeft = Offset(
                                x = if (isCompleting) 0f else size.width - revealWidth,
                                y = 0f
                            ),
                            size = Size(revealWidth, size.height)
                        )
                    }
                }
                .padding(horizontal = 18.dp),
            horizontalArrangement = if (isCompleting) Arrangement.Start else Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (progress > 0f) {
                Icon(
                    imageVector = if (isCompleting) DayloopIcons.Check else DayloopIcons.CalendarSmall,
                    contentDescription = null,
                    tint = swipeContent.copy(alpha = progress),
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isCompleting) "Complete" else "Reschedule",
                    color = swipeContent.copy(alpha = progress),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(offset.roundToInt(), 0) }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    enabled = !task.isCompleted,
                    onDragStopped = {
                        when {
                            offset >= threshold -> onComplete()
                            offset <= -threshold -> onReschedule()
                        }
                        val start = offset
                        scope.launch {
                            if (reducedMotion) {
                                offset = 0f
                            } else {
                                val settle = Animatable(start)
                                settle.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) {
                                    offset = value
                                }
                            }
                        }
                    }
                )
        ) {
            content()
        }
    }
}

@Composable
fun TaskQuickActionsMenu(
    task: TaskItem,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onOpenDetails: () -> Unit,
    onToggleComplete: () -> Unit,
    onReschedule: () -> Unit
) {
    val colors = DayloopTheme.colors
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = colors.surfacePrimary
    ) {
        DropdownMenuItem(
            text = { Text("Open details", color = colors.textPrimary) },
            leadingIcon = {
                Icon(DayloopIcons.Tasks, contentDescription = null, tint = colors.brandPrimaryText)
            },
            onClick = {
                onDismiss()
                onOpenDetails()
            }
        )
        DropdownMenuItem(
            text = {
                Text(
                    if (task.isCompleted) "Reopen task" else "Mark complete",
                    color = colors.textPrimary
                )
            },
            leadingIcon = {
                Icon(DayloopIcons.Check, contentDescription = null, tint = colors.brandPrimaryText)
            },
            onClick = {
                onDismiss()
                onToggleComplete()
            }
        )
        if (!task.isCompleted) {
            DropdownMenuItem(
                text = { Text("Reschedule", color = colors.textPrimary) },
                leadingIcon = {
                    Icon(
                        DayloopIcons.CalendarSmall,
                        contentDescription = null,
                        tint = colors.brandPrimaryText
                    )
                },
                onClick = {
                    onDismiss()
                    onReschedule()
                }
            )
        }
    }
}

@Composable
fun TaskExpandToggle(
    taskTitle: String,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "task_expand_rotation"
    )
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = if (expanded) {
                    "Hide details for $taskTitle"
                } else {
                    "Show details for $taskTitle"
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = DayloopIcons.ChevronDown,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { rotationZ = rotation }
        )
    }
}

@Composable
fun TaskExpandedDetails(
    task: TaskItem,
    expanded: Boolean,
    onToggleSubtask: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    AnimatedVisibility(visible = expanded) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surfaceSecondary)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (task.description.isNotBlank()) {
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            task.subtasks.forEach { subtask ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Checkbox) { onToggleSubtask(subtask.id) }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(
                                if (subtask.isCompleted) colors.brandPrimary else Color.Transparent
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (subtask.isCompleted) {
                            Icon(
                                imageVector = DayloopIcons.Check,
                                contentDescription = null,
                                tint = colors.onBrandPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = subtask.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (subtask.isCompleted) colors.textSecondary else colors.textPrimary,
                        fontSize = 13.sp
                    )
                }
            }
            if (task.description.isBlank() && task.subtasks.isEmpty()) {
                Text(
                    text = "No description or subtasks",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }
    }
}
