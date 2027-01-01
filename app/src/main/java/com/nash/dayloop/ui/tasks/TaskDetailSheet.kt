package com.nash.dayloop.ui.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nash.dayloop.data.reminders.TaskReminderInput
import com.nash.dayloop.data.settings.DateDisplayFormat
import com.nash.dayloop.data.settings.TimeDisplayFormat
import com.nash.dayloop.ui.components.DayloopDatePickerDialog
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskPriority
import com.nash.dayloop.ui.model.TaskStatus
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.PineGreen
import com.nash.dayloop.ui.theme.rememberReducedMotion
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailSheet(
    task: TaskItem,
    onStatusChange: (TaskStatus) -> Unit,
    onToggleSubtask: (String) -> Unit,
    onEditClick: () -> Unit,
    onPlannedDateChange: (LocalDate?) -> Unit,
    onLoadReminders: suspend (String) -> List<TaskReminderInput>,
    onDeleteConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = DayloopTheme.colors
    val preferences = LocalDayloopUserPreferences.current
    val reducedMotion = rememberReducedMotion()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showReschedulePicker by remember { mutableStateOf(false) }
    var reminderLoadAttempt by remember(task.id) { mutableStateOf(0) }
    var taskReminders by remember(task.id) {
        mutableStateOf<List<TaskReminderInput>?>(null)
    }
    var reminderLoadFailed by remember(task.id) { mutableStateOf(false) }

    LaunchedEffect(
        task.id,
        task.status,
        task.plannedDate,
        task.scheduledTime,
        reminderLoadAttempt
    ) {
        taskReminders = null
        reminderLoadFailed = false
        try {
            taskReminders = onLoadReminders(task.id)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            reminderLoadFailed = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfacePrimary,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight * 0.84f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp, top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TaskDetailHeader(task = task, reducedMotion = reducedMotion)

                TaskStatusSelector(
                    selectedStatus = task.status,
                    reducedMotion = reducedMotion,
                    onStatusChange = onStatusChange
                )

                TaskSchedulePanel(
                    task = task,
                    onRescheduleClick = { showReschedulePicker = true }
                )

                TaskReminderSection(
                    reminders = taskReminders,
                    loadFailed = reminderLoadFailed,
                    timeFormat = preferences.timeFormat,
                    dateFormat = preferences.dateFormat,
                    onManageClick = onEditClick,
                    onRetryClick = { reminderLoadAttempt += 1 }
                )

                if (task.subtasks.isNotEmpty()) {
                    TaskSubtasksSection(
                        task = task,
                        reducedMotion = reducedMotion,
                        onToggleSubtask = onToggleSubtask
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onEditClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.brandPrimary,
                            contentColor = if (colors.isDark) PineGreen else Color.White
                        )
                    ) {
                        Icon(
                            imageVector = DayloopIcons.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Edit task",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }

                    Surface(
                        onClick = { showDeleteConfirmation = true },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.priorityUrgentContainer,
                        modifier = Modifier.height(52.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = DayloopIcons.Trash,
                                contentDescription = null,
                                tint = colors.priorityUrgentContent,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "Delete",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.priorityUrgentContent
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            containerColor = colors.surfacePrimary,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = "Delete this task?",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
            },
            text = {
                Text(
                    text = "\"${task.title}\" will be removed from your task list.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmation = false
                        onDeleteConfirm()
                    }
                ) {
                    Text(
                        text = "Delete task",
                        color = colors.priorityUrgentContent,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Keep task", color = colors.textSecondary)
                }
            }
        )
    }

    if (showReschedulePicker) {
        DayloopDatePickerDialog(
            title = if (task.plannedDate == null) "Plan this task" else "Postpone task",
            selectedDate = task.plannedDate,
            confirmLabel = if (task.plannedDate == null) "Set date" else "Reschedule",
            allowClear = true,
            onConfirm = { newDate ->
                if (newDate != task.plannedDate) onPlannedDateChange(newDate)
                showReschedulePicker = false
            },
            onDismiss = { showReschedulePicker = false }
        )
    }
}

@Composable
private fun TaskDetailHeader(
    task: TaskItem,
    reducedMotion: Boolean
) {
    val colors = DayloopTheme.colors
    val preferences = LocalDayloopUserPreferences.current
    val titleColor by animateColorAsState(
        targetValue = if (task.isCompleted) colors.textSecondary else colors.textPrimary,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "detail_title_color"
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = task.priority.containerColor()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(task.priority.dotColor())
                    )
                    Text(
                        text = "${task.priority.label} priority",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = task.priority.textColor()
                    )
                }
            }

            if (task.category.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.surfaceTinted
                ) {
                    Text(
                        text = task.category,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.brandPrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Text(
            text = task.title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                textDecoration = if (task.isCompleted) {
                    TextDecoration.LineThrough
                } else {
                    TextDecoration.None
                }
            ),
            color = titleColor
        )

        if (task.description.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceSecondary
            ) {
                Text(
                    text = task.description,
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        }

        AnimatedVisibility(
            visible = task.isCompleted,
            enter = fadeIn(DayloopMotion.fastSpec(reducedMotion)) +
                scaleIn(DayloopMotion.fastSpec(reducedMotion), initialScale = 0.94f),
            exit = fadeOut(DayloopMotion.fastSpec(reducedMotion)) +
                scaleOut(DayloopMotion.fastSpec(reducedMotion), targetScale = 0.96f)
        ) {
            val completionLabel = task.completedAt?.let { completedAt ->
                val localDateTime = completedAt.atZone(ZoneId.systemDefault()).toLocalDateTime()
                "Completed ${DayloopDateTimeFormatter.formatDateTime(
                    localDateTime,
                    preferences.dateFormat,
                    preferences.timeFormat
                )}"
            } ?: "Completed"

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.surfaceTinted)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = DayloopIcons.Check,
                    contentDescription = null,
                    tint = colors.brandPrimaryText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = completionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.brandPrimaryText
                )
            }
        }
    }
}

@Composable
private fun TaskStatusSelector(
    selectedStatus: TaskStatus,
    reducedMotion: Boolean,
    onStatusChange: (TaskStatus) -> Unit
) {
    val colors = DayloopTheme.colors

    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(
            text = "Progress",
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = colors.textPrimary
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(17.dp))
                .background(colors.surfaceSecondary)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TaskStatus.entries.forEach { status ->
                val selected = selectedStatus == status
                val backgroundColor by animateColorAsState(
                    targetValue = if (selected) colors.brandPrimary else Color.Transparent,
                    animationSpec = DayloopMotion.fastSpec(reducedMotion),
                    label = "detail_status_background_${status.name}"
                )
                val textColor = when {
                    selected && colors.isDark -> PineGreen
                    selected -> Color.White
                    else -> colors.textSecondary
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(backgroundColor)
                        .clickable(
                            onClick = { onStatusChange(status) },
                            role = Role.RadioButton
                        )
                        .semantics { this.selected = selected },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    AnimatedVisibility(
                        visible = selected && status == TaskStatus.COMPLETED,
                        enter = fadeIn(DayloopMotion.fastSpec(reducedMotion)) +
                            scaleIn(DayloopMotion.fastSpec(reducedMotion), initialScale = 0.7f),
                        exit = fadeOut(DayloopMotion.fastSpec(reducedMotion)) +
                            scaleOut(DayloopMotion.fastSpec(reducedMotion), targetScale = 0.7f)
                    ) {
                        Icon(
                            imageVector = DayloopIcons.Check,
                            contentDescription = null,
                            tint = textColor,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(14.dp)
                        )
                    }
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskSchedulePanel(
    task: TaskItem,
    onRescheduleClick: () -> Unit
) {
    val colors = DayloopTheme.colors
    val preferences = LocalDayloopUserPreferences.current
    val today = LocalDate.now()
    val plannedDate = task.plannedDate?.let {
        formatRelativeDate(it, today, preferences.dateFormat)
    } ?: "Not planned"
    val scheduledTime = task.scheduledTime?.let {
        DayloopDateTimeFormatter.formatTime(it, preferences.timeFormat)
    } ?: "No time set"
    val deadline = task.deadline?.let {
        formatRelativeDate(it, today, preferences.dateFormat)
    } ?: "No deadline"
    val deadlineColor = if (isDeadlineOverdue(task.deadline, task.isCompleted, today)) {
        colors.priorityUrgentContent
    } else {
        colors.textPrimary
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceSecondary
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Schedule",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = onRescheduleClick,
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(
                        imageVector = DayloopIcons.CalendarSmall,
                        contentDescription = null,
                        tint = colors.brandPrimaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (task.plannedDate == null) "Plan date" else "Postpone",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.brandPrimaryText
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScheduleDateColumn(
                    label = "Planned",
                    value = plannedDate,
                    supporting = scheduledTime,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .width(1.dp)
                        .height(48.dp)
                        .background(colors.divider)
                )
                ScheduleDateColumn(
                    label = "Deadline",
                    value = deadline,
                    supporting = if (task.deadline == null) {
                        "No alert"
                    } else {
                        task.deadlineAlertPreference.label
                    },
                    valueColor = deadlineColor,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = colors.divider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ScheduleMetric(
                    label = "Duration",
                    value = "${task.durationMinutes} min",
                    modifier = Modifier.weight(1f)
                )
                ScheduleMetric(
                    label = "Energy",
                    value = task.energy.label,
                    modifier = Modifier.weight(1f)
                )
                ScheduleMetric(
                    label = "Flexibility",
                    value = task.flexibility.label,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ScheduleDateColumn(
    label: String,
    value: String,
    supporting: String,
    modifier: Modifier = Modifier,
    valueColor: Color = DayloopTheme.colors.textPrimary
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DayloopTheme.colors.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = supporting,
            style = MaterialTheme.typography.labelSmall,
            color = DayloopTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ScheduleMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DayloopTheme.colors.textSecondary,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = DayloopTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TaskReminderSection(
    reminders: List<TaskReminderInput>?,
    loadFailed: Boolean,
    timeFormat: TimeDisplayFormat,
    dateFormat: DateDisplayFormat,
    onManageClick: () -> Unit,
    onRetryClick: () -> Unit
) {
    val colors = DayloopTheme.colors

    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Reminders",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.textPrimary
                )
                Text(
                    text = "Task notifications",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            TextButton(
                onClick = onManageClick,
                modifier = Modifier.height(40.dp)
            ) {
                Text(
                    text = "Manage",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.brandPrimaryText
                )
                Icon(
                    imageVector = DayloopIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.brandPrimaryText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        when {
            loadFailed -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.priorityUrgentContainer)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Reminder details couldn't be loaded.",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.priorityUrgentContent
                    )
                    TextButton(onClick = onRetryClick) {
                        Text("Retry", color = colors.priorityUrgentContent)
                    }
                }
            }

            reminders == null -> {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colors.brandPrimary
                    )
                    Text(
                        text = "Loading reminders",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            reminders.isEmpty() -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceSecondary)
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = DayloopIcons.Bell,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "No active reminders",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceSecondary)
                ) {
                    reminders.forEachIndexed { index, reminder ->
                        val localDateTime = Instant.ofEpochMilli(reminder.scheduledAtEpochMillis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDateTime()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceTinted),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = DayloopIcons.Bell,
                                    contentDescription = null,
                                    tint = colors.brandPrimaryText,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = reminder.type.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = DayloopDateTimeFormatter.formatDateTime(
                                        localDateTime,
                                        dateFormat,
                                        timeFormat
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        if (index < reminders.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 59.dp, end = 14.dp),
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
private fun TaskSubtasksSection(
    task: TaskItem,
    reducedMotion: Boolean,
    onToggleSubtask: (String) -> Unit
) {
    val colors = DayloopTheme.colors
    val progress by animateFloatAsState(
        targetValue = task.completedSubtaskCount.toFloat() / task.subtasks.size,
        animationSpec = DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion),
        label = "detail_subtask_progress"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Subtasks",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${task.completedSubtaskCount}/${task.subtasks.size} done",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.brandPrimaryText
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(colors.progressTrack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(colors.progressIndicator)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surfaceSecondary)
        ) {
            task.subtasks.forEachIndexed { index, subtask ->
                val checkColor by animateColorAsState(
                    targetValue = if (subtask.isCompleted) colors.brandPrimary else Color.Transparent,
                    animationSpec = DayloopMotion.fastSpec(reducedMotion),
                    label = "detail_subtask_check_${subtask.id}"
                )
                val titleColor by animateColorAsState(
                    targetValue = if (subtask.isCompleted) colors.textSecondary else colors.textPrimary,
                    animationSpec = DayloopMotion.fastSpec(reducedMotion),
                    label = "detail_subtask_title_${subtask.id}"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            onClick = { onToggleSubtask(subtask.id) },
                            role = Role.Checkbox
                        )
                        .semantics {
                            contentDescription = "${subtask.title}, " +
                                if (subtask.isCompleted) "completed" else "incomplete"
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(checkColor)
                            .border(
                                width = 1.6.dp,
                                color = if (subtask.isCompleted) colors.brandPrimary else colors.borderSubtle,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        TaskSubtaskCheck(
                            isCompleted = subtask.isCompleted,
                            reducedMotion = reducedMotion
                        )
                    }
                    Text(
                        text = subtask.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = if (subtask.isCompleted) {
                                TextDecoration.LineThrough
                            } else {
                                TextDecoration.None
                            }
                        ),
                        color = titleColor
                    )
                }

                if (index < task.subtasks.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 48.dp, end = 14.dp),
                        color = colors.divider
                    )
                }
            }

        }
    }
}

@Composable
private fun TaskSubtaskCheck(
    isCompleted: Boolean,
    reducedMotion: Boolean
) {
    val colors = DayloopTheme.colors
    AnimatedVisibility(
        visible = isCompleted,
        enter = fadeIn(DayloopMotion.fastSpec(reducedMotion)) +
            scaleIn(DayloopMotion.fastSpec(reducedMotion), initialScale = 0.7f),
        exit = fadeOut(DayloopMotion.fastSpec(reducedMotion)) +
            scaleOut(DayloopMotion.fastSpec(reducedMotion), targetScale = 0.7f)
    ) {
        Icon(
            imageVector = DayloopIcons.Check,
            contentDescription = null,
            tint = if (colors.isDark) PineGreen else Color.White,
            modifier = Modifier.size(12.dp)
        )
    }
}
