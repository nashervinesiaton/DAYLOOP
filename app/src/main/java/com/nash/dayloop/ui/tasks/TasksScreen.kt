package com.nash.dayloop.ui.tasks

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.components.DayloopDatePickerDialog
import com.nash.dayloop.ui.components.DayloopHeroHeader
import com.nash.dayloop.ui.components.TaskPaginationControls
import com.nash.dayloop.ui.components.taskPageCount
import com.nash.dayloop.ui.components.taskPageItems
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskStatus
import com.nash.dayloop.ui.model.TaskStatusFilter
import com.nash.dayloop.ui.theme.DAYLOOPTheme
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion
import java.time.LocalDate

@Composable
fun TasksScreen(
    tasksState: DayloopTasksStateHolder,
    topPadding: Dp,
    bottomClearance: Dp,
    onTaskStatusChanged: (TaskItem, TaskStatus) -> Unit = { task, status ->
        tasksState.updateTaskStatus(task.id, status)
    },
    onTaskRescheduled: (TaskItem, LocalDate?) -> Unit = { task, date ->
        tasksState.updateTask(task.copy(plannedDate = date))
    },
    onTaskDeleted: (TaskItem) -> Unit = { task -> tasksState.deleteTask(task.id) },
    onTaskSaved: (isEditing: Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val filterState = tasksState.filterState
    val filteredTasks = tasksState.filteredTasks()
    val allTasks = tasksState.tasks
    val categories = allTasks
        .map { it.category.trim() }
        .filter { it.isNotBlank() }
        .distinctBy { it.lowercase() }
        .sortedBy { it.lowercase() }
    val categoryOptions = (categories + listOfNotNull(filterState.categoryFilter))
        .distinctBy { it.lowercase() }
        .sortedBy { it.lowercase() }
    val categoryCounts = categoryOptions.associateWith { category ->
        allTasks.count { it.category.trim().equals(category, ignoreCase = true) }
    }

    val statusCounts = mapOf(
        TaskStatusFilter.ALL to allTasks.size,
        TaskStatusFilter.TODO to allTasks.count { it.status == TaskStatus.TODO },
        TaskStatusFilter.IN_PROGRESS to allTasks.count { it.status == TaskStatus.IN_PROGRESS },
        TaskStatusFilter.COMPLETED to allTasks.count { it.status == TaskStatus.COMPLETED }
    )
    val openCount = allTasks.count { !it.isCompleted }
    val completedCount = allTasks.count { it.isCompleted }

    var taskPage by rememberSaveable(filterState) { mutableIntStateOf(0) }
    val taskPageCount = taskPageCount(filteredTasks.size)
    val currentTaskPage = taskPage.coerceIn(0, (taskPageCount - 1).coerceAtLeast(0))
    val pageTasks = taskPageItems(filteredTasks, currentTaskPage)
    val listState = rememberLazyListState()
    var previousTaskPage by remember { mutableIntStateOf(currentTaskPage) }

    LaunchedEffect(taskPageCount) {
        taskPage = currentTaskPage
    }
    LaunchedEffect(currentTaskPage) {
        if (previousTaskPage != currentTaskPage) {
            listState.animateScrollToItem(TASKS_FIRST_ITEM_INDEX)
            previousTaskPage = currentTaskPage
        }
    }

    var selectedTaskId by remember { mutableStateOf<String?>(null) }
    var rescheduleTaskTarget by remember { mutableStateOf<TaskItem?>(null) }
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
        state = listState,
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
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DayloopHeroHeader(
                    title = "My Tasks",
                    subtitle = "All tasks, across every date.",
                    trailingContent = {
                        Button(
                            onClick = {
                                editingTask = null
                                isEditorOpen = true
                            },
                            interactionSource = newButtonInteraction,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.brandPrimary,
                                contentColor = colors.onBrandPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 0.dp
                            ),
                            modifier = Modifier
                                .height(46.dp)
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
                                text = "Add task",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TaskCountMetric(
                        count = allTasks.size,
                        label = "total",
                        valueColor = colors.textPrimary,
                        reducedMotion = reducedMotion
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .width(1.dp)
                            .height(34.dp)
                            .background(colors.divider)
                    )
                    TaskCountMetric(
                        count = openCount,
                        label = "open",
                        valueColor = colors.brandPrimaryText,
                        reducedMotion = reducedMotion
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .width(1.dp)
                            .height(34.dp)
                            .background(colors.divider)
                    )
                    TaskCountMetric(
                        count = completedCount,
                        label = "completed",
                        valueColor = colors.textSecondary,
                        reducedMotion = reducedMotion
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

        // Category options come from tasks already in the shared task collection.
        item(key = "tasks_category_filters") {
            TasksCategoryFilterRow(
                selectedCategory = filterState.categoryFilter,
                categories = categoryOptions,
                categoryCounts = categoryCounts,
                totalCount = allTasks.size,
                onCategorySelected = tasksState::updateCategoryFilter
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
                items = pageTasks,
                key = { it.id }
            ) { task ->
                ManageableTaskRow(
                    task = task,
                    onOpenDetail = { selectedTaskId = task.id },
                    onToggleComplete = {
                        onTaskStatusChanged(
                            task,
                            if (task.isCompleted) TaskStatus.TODO else TaskStatus.COMPLETED
                        )
                    },
                    onReschedule = { rescheduleTaskTarget = task },
                    onToggleSubtask = { subtaskId ->
                        tasksState.toggleSubtask(task.id, subtaskId)
                    },
                    modifier = Modifier.animateItem(
                        fadeInSpec = DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion),
                        fadeOutSpec = DayloopMotion.fastSpec(reducedMotion),
                        placementSpec = DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion)
                    )
                )
            }
            if (taskPageCount > 1) {
                item(key = "tasks_pagination") {
                    TaskPaginationControls(
                        page = currentTaskPage,
                        pageCount = taskPageCount,
                        itemCount = filteredTasks.size,
                        onPageChange = { taskPage = it }
                    )
                }
            }
        }
    }

    // Detail modal sheet
    if (selectedTask != null) {
        TaskDetailSheet(
            task = selectedTask,
            onStatusChange = { status -> onTaskStatusChanged(selectedTask, status) },
            onToggleSubtask = { subtaskId ->
                tasksState.toggleSubtask(selectedTask.id, subtaskId)
            },
            onEditClick = {
                editingTask = selectedTask
                selectedTaskId = null
                isEditorOpen = true
            },
            onPlannedDateChange = { plannedDate ->
                onTaskRescheduled(selectedTask, plannedDate)
            },
            onLoadReminders = tasksState::getTaskReminders,
            onDeleteConfirm = {
                onTaskDeleted(selectedTask)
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

    rescheduleTaskTarget?.let { task ->
        DayloopDatePickerDialog(
            title = if (task.plannedDate == null) "Plan this task" else "Postpone task",
            selectedDate = task.plannedDate,
            confirmLabel = if (task.plannedDate == null) "Set date" else "Reschedule",
            allowClear = true,
            onConfirm = { date ->
                onTaskRescheduled(task, date)
                rescheduleTaskTarget = null
            },
            onDismiss = { rescheduleTaskTarget = null }
        )
    }
}

private const val TASKS_FIRST_ITEM_INDEX = 5

@Composable
private fun TaskCountMetric(
    count: Int,
    label: String,
    valueColor: Color,
    reducedMotion: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        AnimatedContent(
            targetState = count,
            transitionSpec = {
                fadeIn(DayloopMotion.fastSpec(reducedMotion)) togetherWith
                    fadeOut(DayloopMotion.fastSpec(reducedMotion))
            },
            label = "task_count_$label"
        ) { currentCount ->
            Text(
                text = "$currentCount",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = valueColor
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DayloopTheme.colors.textSecondary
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
