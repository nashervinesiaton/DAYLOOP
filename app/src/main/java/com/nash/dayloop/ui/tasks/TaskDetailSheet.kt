package com.nash.dayloop.ui.tasks

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskStatus
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailSheet(
    task: TaskItem,
    onStatusChange: (TaskStatus) -> Unit,
    onToggleSubtask: (String) -> Unit,
    onEditClick: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = DayloopTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfacePrimary,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header: Priority + Category + Title
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = task.priority.containerColor()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(task.priority.dotColor())
                            )
                            Text(
                                text = task.priority.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = task.priority.textColor()
                            )
                        }
                    }

                    if (task.category.isNotBlank()) {
                        Text(
                            text = task.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }

                Text(
                    text = task.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (task.isCompleted) colors.textSecondary else colors.textPrimary
                )

                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }

            // Quick status switcher
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Status",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskStatus.entries.forEach { status ->
                        val selected = task.status == status
                        val bg by animateColorAsState(
                            targetValue = if (selected) colors.brandPrimary else colors.surfaceSecondary,
                            animationSpec = tween(durationMillis = 150),
                            label = "detail_status_bg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(bg)
                                .clickable { onStatusChange(status) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = status.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = when {
                                    selected && colors.isDark -> com.nash.dayloop.ui.theme.PineGreen
                                    selected -> Color.White
                                    else -> colors.textPrimary
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Clean metadata summary block
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceSecondary
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    DetailInfoRow(
                        label = "Planned date",
                        value = task.plannedDate?.let {
                            formatRelativeDate(
                                it,
                                dateFormat = LocalDayloopUserPreferences.current.dateFormat
                            )
                        } ?: "Not planned"
                    )
                    HorizontalDivider(color = colors.divider)
                    DetailInfoRow(
                        label = "Deadline",
                        value = task.deadline?.let {
                            formatRelativeDate(
                                it,
                                dateFormat = LocalDayloopUserPreferences.current.dateFormat
                            )
                        } ?: "None",
                        valueColor = if (isDeadlineOverdue(task.deadline, task.isCompleted)) {
                            colors.priorityUrgentContent
                        } else {
                            colors.textPrimary
                        }
                    )
                    HorizontalDivider(color = colors.divider)
                    DetailInfoRow(
                        label = "Estimated time",
                        value = "${task.durationMinutes} min"
                    )
                    HorizontalDivider(color = colors.divider)
                    DetailInfoRow(
                        label = "Energy",
                        value = task.energy.label
                    )
                    HorizontalDivider(color = colors.divider)
                    DetailInfoRow(
                        label = "Flexibility",
                        value = task.flexibility.label
                    )
                }
            }

            // Subtasks interactive checklist
            if (task.subtasks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Subtasks",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${task.completedSubtaskCount}/${task.subtasks.size} done",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.textSecondary
                        )
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceSecondary
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            task.subtasks.forEachIndexed { index, subtask ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleSubtask(subtask.id) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (subtask.isCompleted) colors.brandPrimary else Color.Transparent
                                            )
                                            .border(
                                                width = 1.6.dp,
                                                color = if (subtask.isCompleted) colors.brandPrimary else colors.borderSubtle,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (subtask.isCompleted) {
                                            Icon(
                                                imageVector = DayloopIcons.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = subtask.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            textDecoration = if (subtask.isCompleted) {
                                                TextDecoration.LineThrough
                                            } else {
                                                TextDecoration.None
                                            }
                                        ),
                                        color = if (subtask.isCompleted) colors.textSecondary else colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (index < task.subtasks.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 46.dp, end = 14.dp),
                                        color = colors.divider
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onEditClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brandPrimary,
                        contentColor = if (colors.isDark) com.nash.dayloop.ui.theme.PineGreen else Color.White
                    )
                ) {
                    Icon(
                        imageVector = DayloopIcons.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Edit task",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Surface(
                    onClick = { showDeleteConfirmation = true },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.priorityUrgentContainer,
                    modifier = Modifier.height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = DayloopIcons.Trash,
                            contentDescription = "Delete task",
                            tint = colors.priorityUrgentContent,
                            modifier = Modifier.size(18.dp)
                        )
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
                    text = "Delete task?",
                    style = MaterialTheme.typography.titleLarge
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
                        text = "Delete",
                        color = colors.priorityUrgentContent,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text(
                        text = "Cancel",
                        color = colors.textSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    valueColor: Color = DayloopTheme.colors.textPrimary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = DayloopTheme.colors.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFeatureSettings = "tnum"
            ),
            color = valueColor
        )
    }
}
