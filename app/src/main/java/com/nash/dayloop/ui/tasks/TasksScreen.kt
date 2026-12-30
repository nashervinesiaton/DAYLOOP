package com.nash.dayloop.ui.tasks

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskStatus
import com.nash.dayloop.ui.model.TaskStatusFilter
import com.nash.dayloop.ui.theme.DAYLOOPTheme
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.PineGreen
import com.nash.dayloop.ui.theme.rememberReducedMotion

@Composable
fun TasksScreen(
    tasksState: DayloopTasksStateHolder,
    topPadding: Dp,
    bottomClearance: Dp,
    onTaskSaved: (isEditing: Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val filterState = tasksState.filterState
    val filteredTasks = tasksState.filteredTasks()
    val allTasks = tasksState.tasks

    val statusCounts = mapOf(
        TaskStatusFilter.ALL to allTasks.size,
        TaskStatusFilter.TODO to allTasks.count { it.status == TaskStatus.TODO },
        TaskStatusFilter.IN_PROGRESS to allTasks.count { it.status == TaskStatus.IN_PROGRESS },
        TaskStatusFilter.COMPLETED to allTasks.count { it.status == TaskStatus.COMPLETED }
    )
    val openCount = allTasks.count { !it.isCompleted }
    val completedCount = allTasks.count { it.isCompleted }

    var selectedTaskId by remember { mutableStateOf<String?>(null) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }

    val selectedTask = tasksState.findTask(selectedTaskId)
    val newButtonInteraction = remember { MutableInteractionSource() }
    val newButtonPressed by newButtonInteraction.collectIsPressedAsState()
    val newButtonScale by animateFloatAsState(
        targetValue = if (newButtonPressed) 0.95f else 1f,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "new_task_btn_scale"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = topPadding + 14.dp,
            bottom = bottomClearance,
            start = 20.dp,
            end = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Screen header
        item(key = "tasks_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "My Tasks",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                    AnimatedContent(
                        targetState = "$openCount open · $completedCount completed",
                        transitionSpec = {
                            fadeIn(DayloopMotion.fastSpec(reducedMotion)) togetherWith
                                fadeOut(DayloopMotion.fastSpec(reducedMotion))
                        },
                        label = "tasks_summary_transition"
                    ) { summary ->
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Button(
                    onClick = {
                        editingTask = null
                        isEditorOpen = true
                    },
                    interactionSource = newButtonInteraction,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brandPrimary,
                        contentColor = if (colors.isDark) PineGreen else Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp
                    ),
                    modifier = Modifier
                        .height(44.dp)
                        .graphicsLayer {
                            scaleX = newButtonScale
                            scaleY = newButtonScale
                        }
                ) {
                    Icon(
                        imageVector = DayloopIcons.Plus,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "New",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        // Search input
        item(key = "tasks_search") {
            Spacer(modifier = Modifier.height(2.dp))
            TasksSearchBar(
                query = filterState.searchQuery,
                onQueryChange = tasksState::updateSearchQuery
            )
        }

        // Fixed 4-column segmented status filters (no horizontal scroll)
        item(key = "tasks_status_filters") {
            TasksStatusFilterRow(
                selectedFilter = filterState.statusFilter,
                counts = statusCounts,
                onFilterSelected = tasksState::updateStatusFilter
            )
        }

        // Result count + priority filter + sort menu
        item(key = "tasks_priority_sort") {
            TasksPriorityAndSortBar(
                selectedPriority = filterState.priorityFilter,
                selectedSort = filterState.sortOption,
                resultCount = filteredTasks.size,
                onPrioritySelected = tasksState::updatePriorityFilter,
                onSortSelected = tasksState::updateSortOption
            )
        }

        // Animated task list items with smooth add/remove/reorder placement
        if (filteredTasks.isEmpty()) {
            item(key = "tasks_empty") {
                TasksEmptyState(
                    hasActiveFilters = filterState.hasActiveFilters,
                    onActionClick = {
                        if (filterState.hasActiveFilters) {
                            tasksState.clearFilters()
                        } else {
                            editingTask = null
                            isEditorOpen = true
                        }
                    },
                    modifier = Modifier.animateItem(
                        fadeInSpec = DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion),
                        fadeOutSpec = DayloopMotion.fastSpec(reducedMotion),
                        placementSpec = DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion)
                    )
                )
            }
        } else {
            items(
                items = filteredTasks,
                key = { it.id }
            ) { task ->
                ManageableTaskRow(
                    task = task,
                    onOpenDetail = { selectedTaskId = task.id },
                    onToggleComplete = { tasksState.toggleTaskCompletion(task.id) },
                    modifier = Modifier.animateItem(
                        fadeInSpec = DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion),
                        fadeOutSpec = DayloopMotion.fastSpec(reducedMotion),
                        placementSpec = DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion)
                    )
                )
            }
        }
    }

    // Detail modal sheet
    if (selectedTask != null) {
        TaskDetailSheet(
            task = selectedTask,
            onStatusChange = { status ->
                tasksState.updateTaskStatus(selectedTask.id, status)
            },
            onToggleSubtask = { subtaskId ->
                tasksState.toggleSubtask(selectedTask.id, subtaskId)
            },
            onEditClick = {
                editingTask = selectedTask
                selectedTaskId = null
                isEditorOpen = true
            },
            onDeleteConfirm = {
                tasksState.deleteTask(selectedTask.id)
                selectedTaskId = null
            },
            onDismiss = { selectedTaskId = null }
        )
    }

    // Create / Edit modal sheet
    if (isEditorOpen) {
        TaskEditorSheet(
            existingTask = editingTask,
            onSave = tasksState::saveTask,
            onLoadReminders = tasksState::getTaskReminders,
            onTaskSaved = onTaskSaved,
            onDismiss = {
                isEditorOpen = false
                editingTask = null
            }
        )
    }
}

@Preview(
    name = "My Tasks (Light)",
    device = Devices.PHONE,
    showSystemUi = true
)
@Composable
private fun TasksScreenLightPreview() {
    DAYLOOPTheme(darkTheme = false) {
        Surface(color = DayloopTheme.colors.background) {
            TasksScreen(
                tasksState = rememberDayloopTasksState(),
                topPadding = 24.dp,
                bottomClearance = 96.dp
            )
        }
    }
}

@Preview(
    name = "My Tasks (Dark)",
    device = Devices.PHONE,
    showSystemUi = true
)
@Composable
private fun TasksScreenDarkPreview() {
    DAYLOOPTheme(darkTheme = true) {
        Surface(color = DayloopTheme.colors.background) {
            TasksScreen(
                tasksState = rememberDayloopTasksState(),
                topPadding = 24.dp,
                bottomClearance = 96.dp
            )
        }
    }
}
