package com.nash.dayloop.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskPriority
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion

@Composable
fun TaskListSection(
    incompleteTasks: List<TaskItem>,
    completedTasks: List<TaskItem>,
    showCompleted: Boolean,
    onToggleTask: (TaskItem) -> Unit,
    onOpenTaskDetail: (TaskItem) -> Unit,
    onRescheduleTask: (TaskItem) -> Unit,
    onToggleSubtask: (TaskItem, String) -> Unit,
    onToggleCompletedVisibility: () -> Unit,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val taskSectionHeaderRequester = remember { BringIntoViewRequester() }
    var incompletePage by rememberSaveable { mutableIntStateOf(0) }
    var completedPage by rememberSaveable { mutableIntStateOf(0) }
    var taskToCompleteId by remember { mutableStateOf<String?>(null) }
    val taskToComplete = taskToCompleteId?.let { taskId ->
        incompleteTasks.firstOrNull { it.id == taskId }
    }
    val incompletePageCount = taskPageCount(incompleteTasks.size)
    val completedPageCount = taskPageCount(completedTasks.size)
    val currentIncompletePage = incompletePage.coerceIn(0, (incompletePageCount - 1).coerceAtLeast(0))
    val currentCompletedPage = completedPage.coerceIn(0, (completedPageCount - 1).coerceAtLeast(0))
    var previousIncompletePage by remember { mutableIntStateOf(currentIncompletePage) }
    var previousCompletedPage by remember { mutableIntStateOf(currentCompletedPage) }

    LaunchedEffect(incompletePageCount) {
        incompletePage = currentIncompletePage
    }
    LaunchedEffect(completedPageCount) {
        completedPage = currentCompletedPage
    }
    LaunchedEffect(currentIncompletePage) {
        if (previousIncompletePage != currentIncompletePage) {
            taskSectionHeaderRequester.bringIntoView()
            previousIncompletePage = currentIncompletePage
        }
    }
    LaunchedEffect(currentCompletedPage) {
        if (previousCompletedPage != currentCompletedPage) {
            taskSectionHeaderRequester.bringIntoView()
            previousCompletedPage = currentCompletedPage
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(taskSectionHeaderRequester),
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
                    targetState = "${incompleteTasks.size} open · ${completedTasks.size} complete",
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

            TextButton(
                onClick = onViewAllClick,
                modifier = Modifier.height(44.dp)
            ) {
                Text(
                    text = "View all",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.brandPrimaryText
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = DayloopIcons.ArrowRight,
                    contentDescription = null,
                    tint = colors.brandPrimaryText,
                    modifier = Modifier.size(16.dp)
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
                                tint = colors.onBrandPrimary,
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
                AnimatedContent(
                    targetState = currentIncompletePage,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(DayloopMotion.fastSpec(true)) togetherWith
                                fadeOut(DayloopMotion.fastSpec(true))
                        } else if (targetState > initialState) {
                            (fadeIn(DayloopMotion.fastSpec()) +
                                slideInHorizontally(DayloopMotion.fastSpec()) { it / 18 }) togetherWith
                                (fadeOut(DayloopMotion.fastSpec()) +
                                    slideOutHorizontally(DayloopMotion.fastSpec()) { -it / 18 })
                        } else {
                            (fadeIn(DayloopMotion.fastSpec()) +
                                slideInHorizontally(DayloopMotion.fastSpec()) { -it / 18 }) togetherWith
                                (fadeOut(DayloopMotion.fastSpec()) +
                                    slideOutHorizontally(DayloopMotion.fastSpec()) { it / 18 })
                        }
                    },
                    label = "home_incomplete_task_page"
                ) { page ->
                    val pageTasks = taskPageItems(incompleteTasks, page)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        pageTasks.forEachIndexed { index, task ->
                            TaskRowItem(
                                task = task,
                                reducedMotion = reducedMotion,
                                onToggle = { taskToCompleteId = task.id },
                                onOpenDetail = { onOpenTaskDetail(task) },
                                onReschedule = { onRescheduleTask(task) },
                                onToggleSubtask = { subtaskId ->
                                    onToggleSubtask(task, subtaskId)
                                }
                            )
                            if (index < pageTasks.lastIndex) {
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
        if (incompletePageCount > 1) {
            TaskPaginationControls(
                page = currentIncompletePage,
                pageCount = incompletePageCount,
                itemCount = incompleteTasks.size,
                onPageChange = { incompletePage = it }
            )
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
                    AnimatedContent(
                        targetState = currentCompletedPage,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(DayloopMotion.fastSpec(true)) togetherWith
                                    fadeOut(DayloopMotion.fastSpec(true))
                            } else if (targetState > initialState) {
                                (fadeIn(DayloopMotion.fastSpec()) +
                                    slideInHorizontally(DayloopMotion.fastSpec()) { it / 18 }) togetherWith
                                    (fadeOut(DayloopMotion.fastSpec()) +
                                        slideOutHorizontally(DayloopMotion.fastSpec()) { -it / 18 })
                            } else {
                                (fadeIn(DayloopMotion.fastSpec()) +
                                    slideInHorizontally(DayloopMotion.fastSpec()) { -it / 18 }) togetherWith
                                    (fadeOut(DayloopMotion.fastSpec()) +
                                        slideOutHorizontally(DayloopMotion.fastSpec()) { it / 18 })
                            }
                        },
                        label = "home_completed_task_page"
                    ) { page ->
                        val pageTasks = taskPageItems(completedTasks, page)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            pageTasks.forEachIndexed { index, task ->
                                TaskRowItem(
                                    task = task,
                                    reducedMotion = reducedMotion,
                                    onToggle = { onToggleTask(task) },
                                    onOpenDetail = { onOpenTaskDetail(task) },
                                    onReschedule = { onRescheduleTask(task) },
                                    onToggleSubtask = { subtaskId ->
                                        onToggleSubtask(task, subtaskId)
                                    }
                                )
                                if (index < pageTasks.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 88.dp, end = 16.dp),
                                        thickness = 1.dp,
                                        color = colors.divider
                                    )
                                }
                            }
                        }
                    }
                    if (completedPageCount > 1) {
                        TaskPaginationControls(
                            page = currentCompletedPage,
                            pageCount = completedPageCount,
                            itemCount = completedTasks.size,
                            onPageChange = { completedPage = it }
                        )
                    }
                }
            }
        }

    }

    taskToComplete?.let { task ->
        val priorityContainer = when (task.priority) {
            TaskPriority.URGENT -> colors.priorityUrgentContainer
            TaskPriority.HIGH -> colors.priorityHighContainer
            TaskPriority.MEDIUM -> colors.priorityMediumContainer
            TaskPriority.LOW -> colors.priorityLowContainer
        }
        val priorityContent = when (task.priority) {
            TaskPriority.URGENT -> colors.priorityUrgentContent
            TaskPriority.HIGH -> colors.priorityHighContent
            TaskPriority.MEDIUM -> colors.priorityMediumContent
            TaskPriority.LOW -> colors.priorityLowContent
        }
        val taskDetails = if (task.category.isBlank()) {
            "${task.durationMinutes} min"
        } else {
            "${task.category} · ${task.durationMinutes} min"
        }

        Dialog(onDismissRequest = { taskToCompleteId = null }) {
            val dialogShape = RoundedCornerShape(28.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .clip(dialogShape)
                    .background(colors.surfacePrimary)
                    .border(1.dp, colors.borderSubtle, dialogShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(colors.flowSurfaceDeep, colors.flowSurface)
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val diameter = 190.dp.toPx()
                        drawArc(
                            color = colors.flowContent.copy(alpha = 0.08f),
                            startAngle = 35f,
                            sweepAngle = 285f,
                            useCenter = false,
                            topLeft = Offset(size.width - diameter * 0.58f, -diameter * 0.28f),
                            size = Size(diameter, diameter),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "A good stopping point",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.flowContentMuted
                            )
                            Text(
                                text = "Close the loop?",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.flowContent
                            )
                            Text(
                                text = "Mark this task complete.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.flowContentMuted
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))
                        CompletionLoopMark()
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.textPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = taskDetails,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(priorityContainer)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = task.priority.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = priorityContent,
                                maxLines = 1
                            )
                        }
                    }

                    HorizontalDivider(color = colors.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = { taskToCompleteId = null },
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text(
                                text = "Cancel",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary
                            )
                        }

                        Button(
                            onClick = {
                                onToggleTask(task)
                                taskToCompleteId = null
                            },
                            modifier = Modifier.height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.brandPrimary,
                                contentColor = colors.onBrandPrimary
                            )
                        ) {
                            Icon(
                                imageVector = DayloopIcons.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Mark complete",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletionLoopMark() {
    val colors = DayloopTheme.colors
    Box(
        modifier = Modifier.size(76.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val inset = 5.dp.toPx()
            val ringSize = Size(size.width - inset * 2, size.height - inset * 2)
            val ringTopLeft = Offset(inset, inset)
            drawArc(
                color = colors.flowContent.copy(alpha = 0.2f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = ringTopLeft,
                size = ringSize,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawArc(
                color = colors.brandMint,
                startAngle = -90f,
                sweepAngle = 292f,
                useCenter = false,
                topLeft = ringTopLeft,
                size = ringSize,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Icon(
            imageVector = DayloopIcons.Check,
            contentDescription = null,
            tint = colors.flowContent,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
private fun TaskRowItem(
    task: TaskItem,
    reducedMotion: Boolean,
    onToggle: () -> Unit,
    onOpenDetail: () -> Unit,
    onReschedule: () -> Unit,
    onToggleSubtask: (String) -> Unit
) {
    val colors = DayloopTheme.colors
    val timeFormat = LocalDayloopUserPreferences.current.timeFormat
    val hapticFeedback = LocalHapticFeedback.current
    var expanded by rememberSaveable(task.id) { mutableStateOf(false) }
    var quickActionsExpanded by remember { mutableStateOf(false) }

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

    Box(modifier = Modifier.fillMaxWidth()) {
        TaskCardSwipeContainer(
            task = task,
            onComplete = onToggle,
            onReschedule = onReschedule
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                val axisX = 76.dp.toPx()
                drawLine(
                    color = colors.divider,
                    start = Offset(axisX, 0f),
                    end = Offset(axisX, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                drawCircle(
                    color = if (task.isCompleted) colors.brandSage else priorityColor,
                    radius = 3.5.dp.toPx(),
                    center = Offset(axisX, size.height / 2f)
                )
            }
                        .combinedClickable(
                            onClick = onOpenDetail,
                            onLongClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                quickActionsExpanded = true
                            }
                        )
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

        Spacer(modifier = Modifier.width(12.dp))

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

            if (task.isCompleted) {
                Text(
                    text = "Done",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.brandPrimaryText,
                    maxLines = 1
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = task.category,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${task.priority.label} priority",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (task.priority.rank >= TaskPriority.HIGH.rank) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Medium
                            }
                        ),
                        color = priorityTextColor,
                        maxLines = 1
                    )
                }
            }
        }

                    TaskExpandToggle(
                        taskTitle = task.title,
                        expanded = expanded,
                        onClick = { expanded = !expanded }
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Checkbox,
                                onClick = onToggle
                            )
                            .semantics {
                                contentDescription = if (task.isCompleted) {
                                    "Mark ${task.title} incomplete"
                                } else {
                                    "Complete ${task.title}"
                                }
                            },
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
                                    tint = colors.onBrandPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
                TaskExpandedDetails(
                    task = task,
                    expanded = expanded,
                    onToggleSubtask = onToggleSubtask
                )
            }
        }

        TaskQuickActionsMenu(
            task = task,
            expanded = quickActionsExpanded,
            onDismiss = { quickActionsExpanded = false },
            onOpenDetails = onOpenDetail,
            onToggleComplete = onToggle,
            onReschedule = onReschedule
        )
    }
}
