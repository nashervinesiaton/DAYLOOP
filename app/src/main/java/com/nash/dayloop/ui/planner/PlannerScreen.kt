package com.nash.dayloop.ui.planner

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.components.DayloopHeroHeader
import com.nash.dayloop.ui.components.DayloopDatePickerDialog
import com.nash.dayloop.ui.components.TaskCardSwipeContainer
import com.nash.dayloop.ui.components.TaskExpandToggle
import com.nash.dayloop.ui.components.TaskExpandedDetails
import com.nash.dayloop.ui.components.TaskQuickActionsMenu
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskPriority
import com.nash.dayloop.ui.model.TaskStatus
import com.nash.dayloop.ui.tasks.DayloopTasksStateHolder
import com.nash.dayloop.ui.tasks.TaskDetailSheet
import com.nash.dayloop.ui.tasks.TaskEditorSheet
import com.nash.dayloop.ui.tasks.containerColor
import com.nash.dayloop.ui.tasks.dotColor
import com.nash.dayloop.ui.tasks.formatRelativeDate
import com.nash.dayloop.ui.tasks.isDeadlineOverdue
import com.nash.dayloop.ui.tasks.textColor
import com.nash.dayloop.ui.theme.DAYLOOPTheme
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion
import com.nash.dayloop.data.settings.DateDisplayFormat
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class PlannerViewMode(val label: String) {
    MONTH("Month"),
    WEEK("Week"),
    DAY("Day")
}

private data class PlannerCalendarPage(
    val mode: PlannerViewMode,
    val anchorDate: LocalDate
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerScreen(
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
    val today = remember { LocalDate.now() }
    val userPreferences = LocalDayloopUserPreferences.current
    val weekStartsOn = userPreferences.weekStart.dayOfWeek

    var selectedDate by rememberSaveable { mutableStateOf(today) }
    var viewModeName by rememberSaveable { mutableStateOf(PlannerViewMode.MONTH.name) }
    val viewMode = remember(viewModeName) {
        runCatching { PlannerViewMode.valueOf(viewModeName) }.getOrDefault(PlannerViewMode.MONTH)
    }

    var anchorMonth by rememberSaveable { mutableStateOf(YearMonth.now()) }
    var anchorWeekStart by rememberSaveable {
        mutableStateOf(startOfWeek(today, weekStartsOn))
    }

    LaunchedEffect(weekStartsOn) {
        anchorWeekStart = startOfWeek(selectedDate, weekStartsOn)
    }

    // Task editing and detail sheets
    var isEditorOpen by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var selectedTaskId by remember { mutableStateOf<String?>(null) }

    // Reschedule date picker dialog state (rescheduling ONLY modifies plannedDate)
    var rescheduleTaskTarget by remember { mutableStateOf<TaskItem?>(null) }

    val allTasks = tasksState.tasks
    val agendaTasks = remember(allTasks, selectedDate) {
        allTasks.filter { task ->
            task.plannedDate == selectedDate || task.deadline == selectedDate
        }.sortedWith(
            compareBy<TaskItem> { it.plannedDate != selectedDate }
                .thenBy { if (it.plannedDate == selectedDate) it.scheduledTime ?: LocalTime.MAX else LocalTime.MAX }
                .thenBy { it.isCompleted }
                .thenByDescending { it.priority.rank }
                .thenBy { it.durationMinutes }
        )
    }
    val calendarPage = when (viewMode) {
        PlannerViewMode.MONTH -> PlannerCalendarPage(viewMode, anchorMonth.atDay(1))
        PlannerViewMode.WEEK -> PlannerCalendarPage(viewMode, anchorWeekStart)
        PlannerViewMode.DAY -> PlannerCalendarPage(viewMode, selectedDate)
    }

    fun selectDate(newDate: LocalDate) {
        selectedDate = newDate
        anchorMonth = YearMonth.from(newDate)
        anchorWeekStart = startOfWeek(newDate, weekStartsOn)
    }

    fun resetToToday() {
        selectDate(today)
    }

    fun navigatePrev() {
        when (viewMode) {
            PlannerViewMode.MONTH -> anchorMonth = anchorMonth.minusMonths(1)
            PlannerViewMode.WEEK -> anchorWeekStart = anchorWeekStart.minusWeeks(1)
            PlannerViewMode.DAY -> selectDate(selectedDate.minusDays(1))
        }
    }

    fun navigateNext() {
        when (viewMode) {
            PlannerViewMode.MONTH -> anchorMonth = anchorMonth.plusMonths(1)
            PlannerViewMode.WEEK -> anchorWeekStart = anchorWeekStart.plusWeeks(1)
            PlannerViewMode.DAY -> selectDate(selectedDate.plusDays(1))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = topPadding + 14.dp)
            .padding(bottom = bottomClearance)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DayloopHeroHeader(
            title = "Planner",
            subtitle = "Time-block your day around deadlines and focus energy",
            icon = DayloopIcons.Planner
        )

        // 2. Compact Navigation Header (Month/Year display, prev/next arrows, Today button)
        PlannerNavigationHeader(
            viewMode = viewMode,
            anchorMonth = anchorMonth,
            anchorWeekStart = anchorWeekStart,
            selectedDate = selectedDate,
            today = today,
            dateFormat = userPreferences.dateFormat,
            onPrevClick = ::navigatePrev,
            onNextClick = ::navigateNext,
            onTodayClick = ::resetToToday
        )

        // 3. Compact Equal-Width Segmented View Selector (Month | Week | Day)
        PlannerSegmentedControl(
            selectedMode = viewMode,
            reducedMotion = reducedMotion,
            onSelectMode = { mode ->
                viewModeName = mode.name
                if (mode == PlannerViewMode.MONTH) anchorMonth = YearMonth.from(selectedDate)
                if (mode == PlannerViewMode.WEEK) {
                    anchorWeekStart = startOfWeek(selectedDate, weekStartsOn)
                }
            }
        )

        // 4. Calendar Content (Month, Week, Day)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfacePrimary,
            border = BorderStroke(1.dp, colors.borderSubtle.copy(alpha = 0.75f)),
            shadowElevation = 0.5.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedContent(
                    targetState = calendarPage,
                    transitionSpec = {
                        val slideSpec = DayloopMotion.spec<IntOffset>(
                            DayloopMotion.MediumDuration,
                            reducedMotion
                        )
                        val fadeSpec = DayloopMotion.spec<Float>(
                            DayloopMotion.MediumDuration,
                            reducedMotion
                        )
                        if (
                            initialState.mode == targetState.mode &&
                            initialState.anchorDate != targetState.anchorDate
                        ) {
                            val direction = if (
                                targetState.anchorDate.isAfter(initialState.anchorDate)
                            ) 1 else -1
                            (
                                slideInHorizontally(slideSpec) { direction * it / 12 } +
                                    fadeIn(fadeSpec)
                                ) togetherWith (
                                slideOutHorizontally(slideSpec) { -direction * it / 12 } +
                                    fadeOut(fadeSpec)
                                )
                        } else {
                            fadeIn(DayloopMotion.fastSpec(reducedMotion)) togetherWith
                                fadeOut(DayloopMotion.fastSpec(reducedMotion))
                        }
                    },
                    label = "planner_view_transition"
                ) { page ->
                    when (page.mode) {
                        PlannerViewMode.MONTH -> {
                            MonthCalendarView(
                                anchorMonth = YearMonth.from(page.anchorDate),
                                selectedDate = selectedDate,
                                today = today,
                                tasks = allTasks,
                                weekStartsOn = weekStartsOn,
                                reducedMotion = reducedMotion,
                                onSelectDate = ::selectDate
                            )
                        }
                        PlannerViewMode.WEEK -> {
                            WeekCalendarView(
                                anchorWeekStart = page.anchorDate,
                                selectedDate = selectedDate,
                                today = today,
                                tasks = allTasks,
                                reducedMotion = reducedMotion,
                                onSelectDate = ::selectDate
                            )
                        }
                        PlannerViewMode.DAY -> {
                            DayCalendarView(
                                selectedDate = page.anchorDate,
                                today = today,
                                tasks = allTasks,
                                weekStartsOn = weekStartsOn,
                                reducedMotion = reducedMotion,
                                onSelectDate = ::selectDate
                            )
                        }
                    }
                }
                PlannerCalendarLegend()
            }
        }

        HorizontalDivider(color = colors.divider)

        // 5 & 6. Selected Date & Daily Agenda Section
        DailyAgendaSection(
            selectedDate = selectedDate,
            today = today,
            tasks = agendaTasks,
            onAddTask = {
                editingTask = TaskItem(title = "", plannedDate = selectedDate)
                isEditorOpen = true
            },
            onOpenTaskDetail = { task ->
                selectedTaskId = task.id
            },
            onToggleTask = { task ->
                onTaskStatusChanged(
                    task,
                    if (task.isCompleted) TaskStatus.TODO else TaskStatus.COMPLETED
                )
            },
            onRescheduleTask = { task ->
                rescheduleTaskTarget = task
            },
            onToggleSubtask = { task, subtaskId ->
                tasksState.toggleSubtask(task.id, subtaskId)
            }
        )
    }

    // Task Editor Sheet for creation & editing
    if (isEditorOpen) {
        TaskEditorSheet(
            existingTask = editingTask?.takeIf { it.title.isNotBlank() },
            onSave = { saved, reminders ->
                val taskToSave = if (
                    editingTask == null || editingTask?.title?.isBlank() == true
                ) {
                    if (saved.plannedDate == null) saved.copy(plannedDate = selectedDate) else saved
                } else saved
                tasksState.saveTask(taskToSave, reminders)
            },
            onLoadReminders = tasksState::getTaskReminders,
            onTaskSaved = onTaskSaved,
            onDismiss = {
                isEditorOpen = false
                editingTask = null
            }
        )
    }

    // Task Detail Sheet
    val currentSelectedTask = tasksState.findTask(selectedTaskId)
    if (currentSelectedTask != null) {
        TaskDetailSheet(
            task = currentSelectedTask,
            onStatusChange = { newStatus -> onTaskStatusChanged(currentSelectedTask, newStatus) },
            onToggleSubtask = { subId -> tasksState.toggleSubtask(currentSelectedTask.id, subId) },
            onEditClick = {
                editingTask = currentSelectedTask
                selectedTaskId = null
                isEditorOpen = true
            },
            onPlannedDateChange = { plannedDate ->
                onTaskRescheduled(currentSelectedTask, plannedDate)
            },
            onLoadReminders = tasksState::getTaskReminders,
            onDeleteConfirm = {
                onTaskDeleted(currentSelectedTask)
                selectedTaskId = null
            },
            onDismiss = { selectedTaskId = null }
        )
    }

    rescheduleTaskTarget?.let { taskToReschedule ->
        DayloopDatePickerDialog(
            title = "Reschedule task",
            selectedDate = taskToReschedule.plannedDate,
            confirmLabel = "Reschedule",
            allowClear = true,
            onConfirm = { pickedDate ->
                onTaskRescheduled(taskToReschedule, pickedDate)
                if (pickedDate != null) selectDate(pickedDate)
                rescheduleTaskTarget = null
            },
            onDismiss = { rescheduleTaskTarget = null }
        )

    }
}

/**
 * Compact, equal-width segmented control (Month | Week | Day)
 * featuring a smooth Forest Green (#27865B) sliding selection pill.
 */
@Composable
private fun PlannerSegmentedControl(
    selectedMode: PlannerViewMode,
    reducedMotion: Boolean,
    onSelectMode: (PlannerViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val modes = PlannerViewMode.entries
    val selectedIndex = modes.indexOf(selectedMode).coerceAtLeast(0)
    val activeFg = colors.onBrandPrimary

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceSecondary
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp)
                .height(40.dp)
        ) {
            val segmentWidth = maxWidth / modes.size
            val offsetX by animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion),
                label = "planner_mode_offset"
            )

            // Forest Green sliding indicator pill
            Box(
                modifier = Modifier
                    .offset(x = offsetX)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(9.dp))
                    .background(colors.brandPrimary)
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                modes.forEach { mode ->
                    val isSelected = mode == selectedMode
                    val fg by animateColorAsState(
                        targetValue = if (isSelected) activeFg else colors.textSecondary,
                        animationSpec = DayloopMotion.fastSpec(reducedMotion),
                        label = "planner_mode_fg"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(role = Role.Tab) { onSelectMode(mode) }
                            .semantics {
                                this.selected = isSelected
                                contentDescription = "${mode.label} calendar view"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = fg,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact calendar navigation header showing Month & Year, Previous / Next chevrons,
 * and a compact Today button shortcut.
 */
@Composable
private fun PlannerNavigationHeader(
    viewMode: PlannerViewMode,
    anchorMonth: YearMonth,
    anchorWeekStart: LocalDate,
    selectedDate: LocalDate,
    today: LocalDate,
    dateFormat: DateDisplayFormat,
    onPrevClick: () -> Unit,
    onNextClick: () -> Unit,
    onTodayClick: () -> Unit
) {
    val colors = DayloopTheme.colors
    val labelText = when (viewMode) {
        PlannerViewMode.MONTH -> anchorMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
        PlannerViewMode.WEEK -> DayloopDateTimeFormatter.formatDateRange(
            anchorWeekStart,
            anchorWeekStart.plusDays(6),
            dateFormat
        )
        PlannerViewMode.DAY -> DayloopDateTimeFormatter.formatDate(
            selectedDate,
            dateFormat,
            includeWeekday = true
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Date Navigation Chevrons & Label
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceSecondary)
                    .clickable(role = Role.Button, onClick = onPrevClick)
                    .semantics { contentDescription = "Previous period" },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "‹",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
                    color = colors.textPrimary
                )
            }

            Text(
                text = labelText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceSecondary)
                    .clickable(role = Role.Button, onClick = onNextClick)
                    .semantics { contentDescription = "Next period" },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "›",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
                    color = colors.textPrimary
                )
            }
        }

        // Compact Today Shortcut Button
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (selectedDate == today) colors.surfaceTinted else colors.surfaceSecondary,
            border = BorderStroke(1.dp, if (selectedDate == today) colors.brandPrimary.copy(alpha = 0.4f) else colors.borderSubtle),
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onTodayClick)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.brandPrimary)
                )
                Text(
                    text = "Today",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.brandPrimaryText
                )
            }
        }
    }
}

@Composable
private fun PlannerCalendarLegend() {
    val colors = DayloopTheme.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlannerCalendarLegendItem(
            label = "Planned",
            color = colors.brandPrimary
        )
        Spacer(modifier = Modifier.width(16.dp))
        PlannerCalendarLegendItem(
            label = "Deadline",
            color = colors.priorityHigh
        )
    }
}

@Composable
private fun PlannerCalendarLegendItem(
    label: String,
    color: Color
) {
    val colors = DayloopTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun MonthCalendarView(
    anchorMonth: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    tasks: List<TaskItem>,
    weekStartsOn: DayOfWeek,
    reducedMotion: Boolean,
    onSelectDate: (LocalDate) -> Unit
) {
    val colors = DayloopTheme.colors
    val locale = Locale.getDefault()
    val daysOfWeek = remember(weekStartsOn, locale) {
        (0..6).map { offset ->
            weekStartsOn.plus(offset.toLong()).getDisplayName(
                java.time.format.TextStyle.SHORT,
                locale
            ).replaceFirstChar { it.titlecase(locale) }
        }
    }

    val firstDayOfMonth = anchorMonth.atDay(1)
    val daysInMonth = anchorMonth.lengthOfMonth()
    val firstDayOfWeekOffset =
        (firstDayOfMonth.dayOfWeek.value - weekStartsOn.value + 7) % 7

    val totalCells = ((firstDayOfWeekOffset + daysInMonth + 6) / 7) * 7

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Weekday Labels Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            daysOfWeek.forEach { dayName ->
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Calendar Grid
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val rows = totalCells / 7
            for (row in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNumber = cellIndex - firstDayOfWeekOffset + 1
                        val date = if (dayNumber in 1..daysInMonth) {
                            anchorMonth.atDay(dayNumber)
                        } else null

                        Box(modifier = Modifier.weight(1f)) {
                            if (date != null) {
                                val isSelected = date == selectedDate
                                val isToday = date == today
                                val plannedCount = tasks.count { it.plannedDate == date }
                                val deadlineCount = tasks.count { it.deadline == date }

                                CalendarDayCell(
                                    dayNumber = dayNumber,
                                    isSelected = isSelected,
                                    isToday = isToday,
                                    plannedCount = plannedCount,
                                    deadlineCount = deadlineCount,
                                    reducedMotion = reducedMotion,
                                    onClick = { onSelectDate(date) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekCalendarView(
    anchorWeekStart: LocalDate,
    selectedDate: LocalDate,
    today: LocalDate,
    tasks: List<TaskItem>,
    reducedMotion: Boolean,
    onSelectDate: (LocalDate) -> Unit
) {
    val weekDays = remember(anchorWeekStart) {
        (0..6).map { anchorWeekStart.plusDays(it.toLong()) }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        weekDays.forEach { date ->
            val isSelected = date == selectedDate
            val isToday = date == today
            val plannedCount = tasks.count { it.plannedDate == date }
            val deadlineCount = tasks.count { it.deadline == date }

            WeekDayCard(
                date = date,
                isSelected = isSelected,
                isToday = isToday,
                plannedCount = plannedCount,
                deadlineCount = deadlineCount,
                reducedMotion = reducedMotion,
                onClick = { onSelectDate(date) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DayCalendarView(
    selectedDate: LocalDate,
    today: LocalDate,
    tasks: List<TaskItem>,
    weekStartsOn: DayOfWeek,
    reducedMotion: Boolean,
    onSelectDate: (LocalDate) -> Unit
) {
    val colors = DayloopTheme.colors
    val weekStart = remember(selectedDate, weekStartsOn) {
        startOfWeek(selectedDate, weekStartsOn)
    }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Horizontal mini day strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            weekDays.forEach { date ->
                val isSelected = date == selectedDate
                val isToday = date == today
                val plannedCount = tasks.count { it.plannedDate == date }
                val deadlineCount = tasks.count { it.deadline == date }

                WeekDayCard(
                    date = date,
                    isSelected = isSelected,
                    isToday = isToday,
                    plannedCount = plannedCount,
                    deadlineCount = deadlineCount,
                    reducedMotion = reducedMotion,
                    onClick = { onSelectDate(date) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Focus card for the day
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.surfaceSecondary
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (selectedDate == today) "Today's Schedule Focus" else "Focus Schedule",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = DayloopDateTimeFormatter.formatDate(
                            selectedDate,
                            LocalDayloopUserPreferences.current.dateFormat,
                            includeWeekday = true
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceTinted
                ) {
                    Text(
                        text = "${tasks.count { it.plannedDate == selectedDate || it.deadline == selectedDate }} tasks",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.brandPrimaryText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    isSelected: Boolean,
    isToday: Boolean,
    plannedCount: Int,
    deadlineCount: Int,
    reducedMotion: Boolean,
    onClick: () -> Unit
) {
    val colors = DayloopTheme.colors
    val bg by animateColorAsState(
        targetValue = when {
            isSelected -> colors.brandPrimary
            isToday -> colors.surfaceTinted
            else -> Color.Transparent
        },
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "cell_bg"
    )
    val fg by animateColorAsState(
        targetValue = when {
            isSelected -> colors.onBrandPrimary
            isToday -> colors.brandPrimaryText
            else -> colors.textPrimary
        },
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "cell_fg"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "$dayNumber",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = fg
        )

        // The count marks planned tasks; the coral dot marks a deadline.
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 2.dp)
        ) {
            if (plannedCount > 0) {
                Text(
                    text = if (plannedCount > 9) "9+" else "$plannedCount",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isSelected) fg else colors.brandPrimaryText
                )
            }
            if (deadlineCount > 0) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(colors.priorityHigh)
                )
            }
        }
    }
}

@Composable
private fun WeekDayCard(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    plannedCount: Int,
    deadlineCount: Int,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val bg by animateColorAsState(
        targetValue = when {
            isSelected -> colors.brandPrimary
            isToday -> colors.surfaceTinted
            else -> colors.surfaceSecondary
        },
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "week_card_bg"
    )
    val fg by animateColorAsState(
        targetValue = when {
            isSelected -> colors.onBrandPrimary
            isToday -> colors.brandPrimaryText
            else -> colors.textPrimary
        },
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "week_card_fg"
    )

    Surface(
        modifier = modifier
            .height(60.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = if (isToday && !isSelected) BorderStroke(1.dp, colors.brandPrimary.copy(alpha = 0.5f)) else null
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = date.format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault())),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = if (isSelected) fg.copy(alpha = 0.9f) else colors.textSecondary
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = "${date.dayOfMonth}",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = fg
            )

            // Task count and deadline indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                if (plannedCount > 0) {
                    Text(
                        text = if (plannedCount > 9) "9+" else "$plannedCount",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isSelected) fg else colors.brandPrimaryText
                    )
                }
                if (deadlineCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(colors.priorityHigh)
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyAgendaSection(
    selectedDate: LocalDate,
    today: LocalDate,
    tasks: List<TaskItem>,
    onAddTask: () -> Unit,
    onOpenTaskDetail: (TaskItem) -> Unit,
    onToggleTask: (TaskItem) -> Unit,
    onRescheduleTask: (TaskItem) -> Unit,
    onToggleSubtask: (TaskItem, String) -> Unit
) {
    val colors = DayloopTheme.colors
    val formattedDate = formatRelativeDate(
        selectedDate,
        today,
        LocalDayloopUserPreferences.current.dateFormat
    )
    val isPastDate = selectedDate.isBefore(today)
    val plannedTaskCount = tasks.count { it.plannedDate == selectedDate }
    val plannedMinutes = tasks
        .filter { it.plannedDate == selectedDate }
        .sumOf { it.durationMinutes }
    val agendaSummary = when {
        tasks.isEmpty() && isPastDate -> "No tasks recorded"
        tasks.isEmpty() -> "Nothing scheduled or due"
        plannedTaskCount > 0 -> {
            val taskLabel = if (tasks.size == 1) "task" else "tasks"
            "${tasks.size} $taskLabel · $plannedTaskCount scheduled · $plannedMinutes min planned"
        }
        else -> {
            val deadlineLabel = if (tasks.size == 1) "deadline" else "deadlines"
            "${tasks.size} $deadlineLabel"
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Agenda Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary
                )
                Text(
                    text = agendaSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }

            // Quick Add Task Button only for Today or Future dates
            if (!isPastDate) {
                Button(
                    onClick = onAddTask,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brandPrimary,
                        contentColor = colors.onBrandPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = DayloopIcons.Plus,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Add task",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        // Agenda List or Polished Empty State
        if (tasks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                tasks.forEach { task ->
                    androidx.compose.runtime.key(task.id) {
                        AgendaTaskRow(
                            task = task,
                            selectedDate = selectedDate,
                            onOpenDetail = { onOpenTaskDetail(task) },
                            onToggleComplete = { onToggleTask(task) },
                            onReschedule = { onRescheduleTask(task) },
                            onToggleSubtask = { subtaskId ->
                                onToggleSubtask(task, subtaskId)
                            }
                        )
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colors.surfacePrimary,
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceTinted),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = DayloopIcons.Planner,
                            contentDescription = null,
                            tint = colors.brandPrimaryText,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (isPastDate) "Nothing on the record" else "A clear day",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (isPastDate) {
                                "There are no tasks recorded for $formattedDate."
                            } else {
                                "No tasks are scheduled for $formattedDate yet."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        if (!isPastDate) {
                            Surface(
                                onClick = onAddTask,
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceTinted
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = DayloopIcons.Plus,
                                        contentDescription = null,
                                        tint = colors.brandPrimaryText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Add a task",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colors.brandPrimaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AgendaTaskRow(
    task: TaskItem,
    selectedDate: LocalDate,
    onOpenDetail: () -> Unit,
    onToggleComplete: () -> Unit,
    onReschedule: () -> Unit,
    onToggleSubtask: (String) -> Unit
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val preferences = LocalDayloopUserPreferences.current
    val hapticFeedback = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }
    var quickActionsExpanded by remember { mutableStateOf(false) }
    var expanded by rememberSaveable(task.id) { mutableStateOf(false) }

    val isPlannedOnSelectedDate = task.plannedDate == selectedDate
    val isDeadlineOnSelectedDate = task.deadline == selectedDate
    val isOverdue = isDeadlineOverdue(task.deadline, task.isCompleted)
    val timeLabel = when {
        isPlannedOnSelectedDate && task.scheduledTime != null ->
            DayloopDateTimeFormatter.formatTime(task.scheduledTime, preferences.timeFormat)
        isPlannedOnSelectedDate -> "Anytime"
        else -> "Due"
    }

    val containerColor by animateColorAsState(
        targetValue = if (task.isCompleted) colors.completedSurface else colors.surfacePrimary,
        animationSpec = DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion),
        label = "agenda_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            task.isCompleted -> colors.borderSubtle.copy(alpha = 0.45f)
            isOverdue -> colors.priorityUrgent.copy(alpha = 0.45f)
            task.priority == TaskPriority.URGENT -> colors.priorityUrgent.copy(alpha = 0.42f)
            else -> colors.borderSubtle.copy(alpha = 0.85f)
        },
        animationSpec = DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion),
        label = "agenda_border"
    )
    val checkFill by animateColorAsState(
        targetValue = if (task.isCompleted) colors.brandPrimary else Color.Transparent,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "agenda_check_fill"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (task.isCompleted) 0.72f else 1f,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "agenda_content_alpha"
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        TaskCardSwipeContainer(
            task = task,
            onComplete = onToggleComplete,
            onReschedule = onReschedule
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
        Column(
            modifier = Modifier
                .width(56.dp)
                .padding(top = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isPlannedOnSelectedDate) colors.brandPrimaryText else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(7.dp)
                    .background(colors.divider)
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (task.isCompleted) colors.brandSage else task.priority.dotColor()
                    )
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(12.dp)
                    .background(colors.divider)
            )
        }

        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column {
                Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        role = Role.Button,
                        onClick = onOpenDetail,
                        onLongClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            quickActionsExpanded = true
                        }
                    )
                    .padding(start = 12.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(checkFill)
                        .then(
                            if (task.isCompleted) Modifier
                            else Modifier.border(1.dp, colors.borderSubtle, CircleShape)
                        )
                        .clickable(role = Role.Checkbox, onClick = onToggleComplete)
                        .semantics {
                            contentDescription = if (task.isCompleted) {
                                "Mark ${task.title} incomplete"
                            } else {
                                "Complete ${task.title}"
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (task.isCompleted) {
                        Icon(
                            imageVector = DayloopIcons.Check,
                            contentDescription = null,
                            tint = colors.onBrandPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { alpha = contentAlpha },
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (task.isCompleted) FontWeight.Normal else FontWeight.SemiBold,
                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (task.isCompleted) colors.textSecondary else colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${task.durationMinutes} min",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.textSecondary
                        )

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = task.priority.containerColor()
                        ) {
                            Text(
                                text = task.priority.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = task.priority.textColor(),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        val statusColor = if (task.isCompleted) {
                            colors.brandPrimaryText
                        } else {
                            colors.textSecondary
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (task.isCompleted) {
                                colors.completedSurface
                            } else if (task.status == TaskStatus.IN_PROGRESS) {
                                colors.surfaceTinted
                            } else {
                                colors.surfaceSecondary
                            }
                        ) {
                            Text(
                                text = task.status.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        if (isPlannedOnSelectedDate) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.surfaceTinted
                            ) {
                                Text(
                                    text = "Scheduled",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = colors.brandPrimaryText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (isDeadlineOnSelectedDate) {
                            task.deadline?.let { deadline ->
                                val deadlineText = if (isOverdue) {
                                    "Overdue"
                                } else {
                                    "Due ${formatRelativeDate(
                                        deadline,
                                        selectedDate,
                                        preferences.dateFormat
                                    )}"
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isOverdue) {
                                        colors.priorityUrgentContainer
                                    } else {
                                        colors.priorityHighContainer
                                    }
                                ) {
                                    Text(
                                        text = deadlineText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isOverdue) {
                                            colors.priorityUrgentContent
                                        } else {
                                            colors.priorityHighContent
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                TaskExpandToggle(
                    taskTitle = task.title,
                    expanded = expanded,
                    onClick = { expanded = !expanded }
                )

                // Quick reschedule action menu
                Box {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { menuExpanded = true }
                            .semantics { contentDescription = "Task options" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = DayloopIcons.Sort,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colors.surfacePrimary
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = DayloopIcons.CalendarSmall,
                                        contentDescription = null,
                                        tint = colors.brandPrimaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Reschedule task…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary
                                    )
                                }
                            },
                            onClick = {
                                menuExpanded = false
                                onReschedule()
                            }
                        )
                        }
                        TaskExpandedDetails(
                            task = task,
                            expanded = expanded,
                            onToggleSubtask = onToggleSubtask,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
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
}

private fun startOfWeek(date: LocalDate, weekStartsOn: DayOfWeek): LocalDate {
    val daysFromWeekStart = (date.dayOfWeek.value - weekStartsOn.value + 7) % 7
    return date.minusDays(daysFromWeekStart.toLong())
}

@Preview(name = "Planner Screen (Light)")
@Composable
private fun PlannerScreenLightPreview() {
    DAYLOOPTheme(darkTheme = false) {
        Surface(color = DayloopTheme.colors.background) {
            PlannerScreen(
                tasksState = DayloopTasksStateHolder(),
                topPadding = 24.dp,
                bottomClearance = 80.dp
            )
        }
    }
}

@Preview(name = "Planner Screen (Dark)")
@Composable
private fun PlannerScreenDarkPreview() {
    DAYLOOPTheme(darkTheme = true) {
        Surface(color = DayloopTheme.colors.background) {
            PlannerScreen(
                tasksState = DayloopTasksStateHolder(),
                topPadding = 24.dp,
                bottomClearance = 80.dp
            )
        }
    }
}
