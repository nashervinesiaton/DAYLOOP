package com.nash.dayloop.ui.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.components.TaskCardSwipeContainer
import com.nash.dayloop.ui.components.TaskExpandToggle
import com.nash.dayloop.ui.components.TaskExpandedDetails
import com.nash.dayloop.ui.components.TaskQuickActionsMenu
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskPriority
import com.nash.dayloop.ui.model.TaskSortOption
import com.nash.dayloop.ui.model.TaskStatus
import com.nash.dayloop.ui.model.TaskStatusFilter
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences
import com.nash.dayloop.ui.theme.rememberReducedMotion

@Composable
fun TasksSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val focusManager = LocalFocusManager.current
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) colors.brandPrimary else colors.borderSubtle,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "search_border_color"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isFocused) colors.brandPrimary else colors.textSecondary,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "search_icon_color"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfacePrimary,
        shadowElevation = if (isFocused) 2.dp else 0.5.dp,
        border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = DayloopIcons.Search,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search tasks, notes, or category",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    interactionSource = interactionSource,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.textPrimary
                    ),
                    cursorBrush = SolidColor(colors.brandPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(DayloopMotion.fastSpec(reducedMotion)) + scaleIn(DayloopMotion.fastSpec(reducedMotion), initialScale = 0.7f),
                exit = fadeOut(DayloopMotion.fastSpec(reducedMotion)) + scaleOut(DayloopMotion.fastSpec(reducedMotion), targetScale = 0.7f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onQueryChange("") }
                        .semantics { contentDescription = "Clear search" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = DayloopIcons.Close,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TasksStatusFilterRow(
    selectedFilter: TaskStatusFilter,
    counts: Map<TaskStatusFilter, Int>,
    onFilterSelected: (TaskStatusFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val filters = TaskStatusFilter.entries

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        filters.forEach { filter ->
            val isSelected = filter == selectedFilter
            val textColor = if (isSelected) {
                colors.onBrandPrimary
            } else {
                colors.textPrimary
            }
            val count = counts[filter] ?: 0
            val chipColor by animateColorAsState(
                targetValue = if (isSelected) colors.brandPrimary else colors.surfacePrimary,
                animationSpec = DayloopMotion.fastSpec(reducedMotion),
                label = "status_filter_chip_${filter.name}"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) Color.Transparent else colors.borderSubtle,
                animationSpec = DayloopMotion.fastSpec(reducedMotion),
                label = "status_filter_border_${filter.name}"
            )

            Surface(
                onClick = { onFilterSelected(filter) },
                modifier = Modifier
                    .height(46.dp)
                    .semantics { selected = isSelected },
                shape = RoundedCornerShape(15.dp),
                color = chipColor,
                border = BorderStroke(1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1
                    )
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (isSelected) textColor.copy(alpha = 0.82f) else colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun TasksCategoryFilterRow(
    selectedCategory: String?,
    categories: List<String>,
    categoryCounts: Map<String, Int>,
    totalCount: Int,
    onCategorySelected: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val allSelected = selectedCategory == null

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Categories",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = colors.textSecondary
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TaskCategoryFilterChip(
                label = "All categories",
                count = totalCount,
                selected = allSelected,
                onClick = { onCategorySelected(null) }
            )
            categories.forEach { category ->
                TaskCategoryFilterChip(
                    label = category,
                    count = categoryCounts[category] ?: 0,
                    selected = selectedCategory.equals(category, ignoreCase = true),
                    onClick = { onCategorySelected(category) }
                )
            }
        }
    }
}

@Composable
private fun TaskCategoryFilterChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) colors.brandPrimary else colors.surfacePrimary,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "category_filter_background_$label"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Color.Transparent else colors.borderSubtle,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "category_filter_border_$label"
    )
    val textColor = if (selected) {
        colors.onBrandPrimary
    } else {
        colors.textPrimary
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .height(42.dp)
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(14.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (selected) textColor.copy(alpha = 0.82f) else colors.textSecondary
            )
        }
    }
}

@Composable
fun TasksPriorityAndSortBar(
    selectedPriority: TaskPriority?,
    selectedSort: TaskSortOption,
    resultCount: Int,
    onPrioritySelected: (TaskPriority?) -> Unit,
    onSortSelected: (TaskSortOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    var priorityMenuExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = if (resultCount == 1) "1 task" else "$resultCount tasks",
            style = MaterialTheme.typography.labelMedium.copy(
                fontFeatureSettings = "tnum"
            ),
            color = colors.textSecondary
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                val active = selectedPriority != null
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) colors.surfaceTinted else colors.surfaceSecondary.copy(alpha = 0.7f),
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { priorityMenuExpanded = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (selectedPriority != null) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(selectedPriority.dotColor())
                            )
                        } else {
                            Icon(
                                imageVector = DayloopIcons.Flag,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = selectedPriority?.label ?: "Priority",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) colors.brandPrimaryText else colors.textPrimary
                        )
                        Icon(
                            imageVector = DayloopIcons.ChevronDown,
                            contentDescription = null,
                            tint = if (active) colors.brandPrimaryText else colors.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = priorityMenuExpanded,
                    onDismissRequest = { priorityMenuExpanded = false },
                    containerColor = colors.surfacePrimary
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "All priorities",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selectedPriority == null) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedPriority == null) colors.brandPrimaryText else colors.textPrimary
                            )
                        },
                        onClick = {
                            onPrioritySelected(null)
                            priorityMenuExpanded = false
                        }
                    )
                    TaskPriority.entries.reversed().forEach { priority ->
                        val isCurrent = selectedPriority == priority
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(priority.dotColor())
                                    )
                                    Text(
                                        text = priority.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isCurrent) colors.brandPrimaryText else colors.textPrimary
                                    )
                                }
                            },
                            onClick = {
                                onPrioritySelected(priority)
                                priorityMenuExpanded = false
                            }
                        )
                    }
                }
            }

            Box {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceSecondary.copy(alpha = 0.7f),
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { sortMenuExpanded = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = DayloopIcons.Sort,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Sort: ${selectedSort.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textPrimary
                        )
                    }
                }

                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false },
                    containerColor = colors.surfacePrimary
                ) {
                    TaskSortOption.entries.forEach { option ->
                        val isCurrent = selectedSort == option
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) colors.brandPrimaryText else colors.textPrimary
                                )
                            },
                            onClick = {
                                onSortSelected(option)
                                sortMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageableTaskRow(
    task: TaskItem,
    onOpenDetail: () -> Unit,
    onToggleComplete: () -> Unit,
    onReschedule: () -> Unit,
    onToggleSubtask: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val dotColor = task.priority.dotColor()
    val priorityText = task.priority.textColor()
    val overdue = isDeadlineOverdue(task.deadline, task.isCompleted)
    val preferences = LocalDayloopUserPreferences.current
    val hapticFeedback = LocalHapticFeedback.current
    var expanded by rememberSaveable(task.id) { mutableStateOf(false) }
    var quickActionsExpanded by remember { mutableStateOf(false) }
    val scheduledTime = task.scheduledTime?.let {
        DayloopDateTimeFormatter.formatTime(it, preferences.timeFormat)
    }

    val containerColor by animateColorAsState(
        targetValue = if (task.isCompleted) colors.completedSurface else colors.surfacePrimary,
        animationSpec = DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion),
        label = "task_card_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            task.isCompleted -> colors.borderSubtle.copy(alpha = 0.45f)
            task.priority == TaskPriority.URGENT -> colors.priorityUrgent.copy(alpha = 0.42f)
            task.priority == TaskPriority.HIGH -> colors.priorityHigh.copy(alpha = 0.30f)
            else -> colors.borderSubtle.copy(alpha = 0.85f)
        },
        animationSpec = DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion),
        label = "task_card_border"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (task.isCompleted) 0.72f else 1f,
        animationSpec = DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion),
        label = "task_card_alpha"
    )
    val titleColor by animateColorAsState(
        targetValue = if (task.isCompleted) colors.textSecondary else colors.textPrimary,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "task_title_color"
    )
    val checkFill by animateColorAsState(
        targetValue = if (task.isCompleted) colors.brandPrimary else Color.Transparent,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "manage_check_fill"
    )
    val checkBorder by animateColorAsState(
        targetValue = if (task.isCompleted) colors.brandPrimary else colors.borderSubtle,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "manage_check_border"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (task.isCompleted) 1.0f else 0.96f,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "manage_check_scale"
    )

    val elevation = when {
        task.isCompleted -> 0.dp
        task.priority.rank >= TaskPriority.HIGH.rank -> 2.dp
        else -> 0.75.dp
    }

    Box(modifier = modifier.fillMaxWidth()) {
        TaskCardSwipeContainer(
            task = task,
            onComplete = onToggleComplete,
            onReschedule = onReschedule
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = containerColor,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = elevation
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = onOpenDetail,
                                onLongClick = {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                    quickActionsExpanded = true
                                }
                            )
                            .padding(start = 14.dp, end = 6.dp, top = 13.dp, bottom = 13.dp),
                        verticalAlignment = Alignment.Top
                    ) {
            // Subtle vertical priority indicator strip on active tasks, soft dot when done
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .width(if (task.isCompleted) 8.dp else 3.5.dp)
                    .height(if (task.isCompleted) 8.dp else 32.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(
                        if (task.isCompleted) colors.brandSage.copy(alpha = 0.65f) else dotColor
                    )
            )

            Spacer(modifier = Modifier.width(if (task.isCompleted) 12.dp else 13.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { alpha = contentAlpha },
                verticalArrangement = Arrangement.spacedBy(4.dp)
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

                if (task.description.isNotBlank() && !task.isCompleted) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Scannable metadata line
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (task.category.isNotBlank()) {
                        Text(
                            text = task.category,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(colors.surfaceTinted)
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.brandPrimaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    scheduledTime?.let { time ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = DayloopIcons.Clock,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = time,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textSecondary
                            )
                        }
                        MetadataSeparator()
                    }
                    Text(
                        text = "${task.durationMinutes} min",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textSecondary
                    )
                    MetadataSeparator()
                    Text(
                        text = if (task.isCompleted) "Completed" else task.priority.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (!task.isCompleted && task.priority.rank >= TaskPriority.HIGH.rank) {
                                FontWeight.Bold
                            } else {
                                FontWeight.Medium
                            }
                        ),
                        color = if (task.isCompleted) colors.brandPrimaryText else priorityText
                    )
                    if (task.status == TaskStatus.IN_PROGRESS) {
                        MetadataSeparator()
                        Text(
                            text = "In progress",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.brandPrimaryText
                        )
                    }
                }

                // Separate Planned date & Deadline metadata when present
                val hasScheduleMeta = task.plannedDate != null || task.deadline != null || task.subtasks.isNotEmpty()
                if (hasScheduleMeta) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(top = 1.dp)
                    ) {
                        if (task.plannedDate != null) {
                            Text(
                                text = "Plan: ${formatRelativeDate(
                                    task.plannedDate,
                                        dateFormat = preferences.dateFormat
                                )}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        if (task.deadline != null) {
                            Text(
                                text = "Due: ${formatRelativeDate(
                                    task.deadline,
                                    dateFormat = preferences.dateFormat
                                )}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (overdue) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (overdue) colors.priorityUrgentContent else colors.textSecondary
                            )
                        }
                        if (task.subtasks.isNotEmpty()) {
                            Text(
                                text = "${task.completedSubtaskCount}/${task.subtasks.size} steps",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

                        TaskExpandToggle(
                            taskTitle = task.title,
                            expanded = expanded,
                            onClick = { expanded = !expanded }
                        )

                        // Independent 48dp touch target for completion toggle
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Checkbox,
                                    onClick = onToggleComplete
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
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        }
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
                        TaskExpandedDetails(
                            task = task,
                            expanded = expanded,
                            onToggleSubtask = onToggleSubtask
                        )
                    }
                }
            }

            TaskQuickActionsMenu(
                task = task,
                expanded = quickActionsExpanded,
                onDismiss = { quickActionsExpanded = false },
                onOpenDetails = onOpenDetail,
                onToggleComplete = onToggleComplete,
                onReschedule = onReschedule
            )
        }
    }
}

@Composable
private fun MetadataSeparator() {
    Text(
        text = "·",
        style = MaterialTheme.typography.labelSmall,
        color = DayloopTheme.colors.textSecondary
    )
}

@Composable
fun TasksEmptyState(
    hasActiveFilters: Boolean,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceSecondary,
        border = BorderStroke(1.dp, colors.borderSubtle.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(colors.surfaceTinted),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (hasActiveFilters) DayloopIcons.Search else DayloopIcons.Tasks,
                        contentDescription = null,
                        tint = colors.brandPrimaryText,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (hasActiveFilters) "No tasks match this view" else "A fresh start",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (hasActiveFilters) {
                            "Broaden your search or clear the current filters."
                        } else {
                            "Add your first task and start shaping your day."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            Surface(
                onClick = onActionClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (hasActiveFilters) colors.surfaceTinted else colors.brandPrimary
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (!hasActiveFilters) {
                        Icon(
                            imageVector = DayloopIcons.Plus,
                            contentDescription = null,
                            tint = colors.onBrandPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                    }
                    Text(
                        text = if (hasActiveFilters) "Clear filters" else "Add task",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (hasActiveFilters) colors.brandPrimaryText else {
                            colors.onBrandPrimary
                        }
                    )
                }
            }
        }
    }
}
