package com.nash.dayloop.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.mutableIntStateOf
import com.nash.dayloop.ui.components.DailyProgressSection
import com.nash.dayloop.ui.components.DashboardHeader
import com.nash.dayloop.ui.components.DayloopBottomBar
import com.nash.dayloop.ui.components.DayloopDatePickerDialog
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.components.FlowEngineCard
import com.nash.dayloop.ui.components.TaskListSection
import com.nash.dayloop.ui.components.UpcomingDeadlinesSection
import com.nash.dayloop.ui.flow.FlowEngine
import com.nash.dayloop.ui.flow.FlowEngineSheet
import com.nash.dayloop.ui.flow.FocusSessionDialog
import com.nash.dayloop.data.ReflectionRepository
import com.nash.dayloop.data.reminders.ReminderScheduler
import com.nash.dayloop.data.settings.AppThemeMode
import com.nash.dayloop.data.settings.DateDisplayFormat
import com.nash.dayloop.data.settings.DayloopUserPreferences
import com.nash.dayloop.data.settings.NotificationPreferences
import com.nash.dayloop.data.settings.TimeDisplayFormat
import com.nash.dayloop.data.settings.WeekStart
import com.nash.dayloop.ui.model.DashboardUiState
import com.nash.dayloop.ui.model.dailyProgressMilestoneAfterCompletion
import com.nash.dayloop.ui.model.NavDestination
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskStatus
import com.nash.dayloop.ui.insights.ReflectionLoopScreen
import com.nash.dayloop.ui.planner.PlannerScreen
import com.nash.dayloop.ui.tasks.TaskDetailSheet
import com.nash.dayloop.ui.tasks.TaskEditorSheet
import com.nash.dayloop.ui.tasks.TasksScreen
import com.nash.dayloop.ui.tasks.rememberDayloopTasksState
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences
import com.nash.dayloop.ui.settings.SettingsScreen
import com.nash.dayloop.ui.theme.DAYLOOPTheme
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion
import java.time.LocalDate
import java.time.LocalTime
import java.io.IOException
import android.util.Log
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

private val FloatingNavClearance = 112.dp

@Composable
fun DayloopHomeScreen(
    modifier: Modifier = Modifier,
    initialState: DashboardUiState = DashboardUiState(),
    previewTime: LocalTime? = null,
    previewDate: LocalDate? = null,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    themePreferenceError: Boolean = false,
    userPreferences: DayloopUserPreferences = DayloopUserPreferences.DEFAULT,
    userPreferencesError: Boolean = false,
    onWeekStartChange: (WeekStart) -> Unit = {},
    onTimeFormatChange: (TimeDisplayFormat) -> Unit = {},
    onDateFormatChange: (DateDisplayFormat) -> Unit = {},
    onDefaultTaskDurationChange: (Int) -> Unit = {},
    onSaveUserPreferences: suspend (DayloopUserPreferences) -> Result<Unit> = {
        Result.success(Unit)
    },
    onThemeModeChange: (AppThemeMode) -> Unit = {}
) {
    // Shared MVVM-compatible task state keeps Home and Tasks synchronized across navigation.
    val tasksState = rememberDayloopTasksState(initialTasks = initialState.tasks)
    val reflectionRepository = remember(tasksState.taskRepository) {
        tasksState.taskRepository?.let(::ReflectionRepository)
    }
    var selectedDestinationName by rememberSaveable { mutableStateOf(initialState.selectedDestination.name) }
    val selectedDestination = remember(selectedDestinationName) {
        runCatching { NavDestination.valueOf(selectedDestinationName) }.getOrDefault(NavDestination.HOME)
    }
    var isPreferencesDirty by remember { mutableStateOf(false) }
    var pendingExitDestination by remember { mutableStateOf<NavDestination?>(null) }
    var showCompletedTasks by rememberSaveable { mutableStateOf(initialState.showCompletedTasks) }
    var isFlowSheetOpen by remember { mutableStateOf(initialState.isFlowSheetOpen) }
    var isHomeEditorOpen by remember { mutableStateOf(false) }
    var homeEditingTask by remember { mutableStateOf<TaskItem?>(null) }
    var dailyProgressMilestone by remember { mutableIntStateOf(0) }
    var dailyProgressMilestoneEvent by remember { mutableIntStateOf(0) }
    var selectedFlowMinutes by rememberSaveable { mutableStateOf(initialState.selectedFlowMinutes) }
    var selectedFlowEnergy by remember { mutableStateOf(initialState.selectedFlowEnergy) }
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current
    val context = LocalContext.current
    val notificationPreferences = remember(context) {
        NotificationPreferences(context.applicationContext)
    }
    var notificationPreferenceReadError by remember { mutableStateOf(false) }
    val taskRemindersEnabled by remember(notificationPreferences) {
        notificationPreferences.taskRemindersEnabled.catch { error ->
            if (error is IOException) {
                Log.e("DayloopSettings", "Unable to read task reminder preference.", error)
                notificationPreferenceReadError = true
                emit(true)
            } else {
                throw error
            }
        }
    }.collectAsState(initial = true)
    val deadlineAlertsEnabled by remember(notificationPreferences) {
        notificationPreferences.deadlineAlertsEnabled.catch { error ->
            if (error is IOException) {
                Log.e("DayloopSettings", "Unable to read deadline alert preference.", error)
                notificationPreferenceReadError = true
                emit(true)
            } else {
                throw error
            }
        }
    }.collectAsState(initial = true)
    LaunchedEffect(tasksState.storageError) {
        if (tasksState.storageError) {
            snackbarHostState.showSnackbar("Task changes could not be saved. Please try again.")
        }
    }
    LaunchedEffect(
        tasksState.reminderPermissionError,
        tasksState.deadlineAlertPermissionError
    ) {
        if (tasksState.reminderPermissionError || tasksState.deadlineAlertPermissionError) {
            val result = snackbarHostState.showSnackbar(
                message = "Exact-alarm access is off; reminder or deadline-alert times could not be updated.",
                actionLabel = "Open settings",
                withDismissAction = true
            )
            if (result == SnackbarResult.ActionPerformed) {
                context.startActivity(ReminderScheduler.exactAlarmSettingsIntent(context))
            }
            tasksState.clearReminderPermissionError()
        }
    }

    // Active focus session state
    var activeFocusTask by remember { mutableStateOf<TaskItem?>(null) }
    var activeFocusMinutes by rememberSaveable { mutableIntStateOf(30) }
    var selectedDetailTask by remember { mutableStateOf<TaskItem?>(null) }
    var rescheduleTaskTarget by remember { mutableStateOf<TaskItem?>(null) }

    fun applyTaskUpdate(
        previous: TaskItem,
        updated: TaskItem,
        successMessage: String,
        restore: (TaskItem) -> TaskItem
    ) {
        val today = LocalDate.now()
        val milestoneOnCompletion = if (
            !previous.isCompleted &&
            updated.isCompleted &&
            previous.plannedDate == today
        ) {
            val todayTasks = tasksState.tasks.filter { it.plannedDate == today }
            dailyProgressMilestoneAfterCompletion(
                completedCountBefore = todayTasks.count { it.isCompleted },
                totalCount = todayTasks.size
            )
        } else {
            null
        }

        snackbarScope.launch {
            val activityIds = tasksState.updateTaskAndWait(updated) ?: return@launch
            if (milestoneOnCompletion != null) {
                dailyProgressMilestone = milestoneOnCompletion
                dailyProgressMilestoneEvent++
            } else if (dailyProgressMilestone != 0) {
                dailyProgressMilestone = 0
                dailyProgressMilestoneEvent++
            }
            hapticFeedback.performHapticFeedback(
                if (milestoneOnCompletion != null) {
                    HapticFeedbackType.GestureThresholdActivate
                } else {
                    HapticFeedbackType.Confirm
                }
            )
            val result = snackbarHostState.showSnackbar(
                message = successMessage,
                actionLabel = "Undo",
                withDismissAction = true
            )
            if (result == SnackbarResult.ActionPerformed) {
                val latest = tasksState.findTask(previous.id) ?: return@launch
                if (tasksState.undoTaskUpdate(restore(latest), activityIds)) {
                    dailyProgressMilestone = 0
                    dailyProgressMilestoneEvent++
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    snackbarHostState.showSnackbar("Change undone.")
                }
            }
        }
    }

    fun changeTaskStatus(task: TaskItem, status: TaskStatus, actualMinutes: Int? = null) {
        val current = tasksState.findTask(task.id) ?: return
        val updated = current.copy(
            status = status,
            actualDurationMinutes = actualMinutes ?: current.actualDurationMinutes
        )
        applyTaskUpdate(
            previous = current,
            updated = updated,
            successMessage = if (status == TaskStatus.COMPLETED) {
                "Task completed."
            } else {
                "Task status updated."
            },
            restore = {
                it.copy(
                    status = current.status,
                    completedAt = current.completedAt,
                    actualDurationMinutes = current.actualDurationMinutes
                )
            }
        )
    }

    fun rescheduleTask(task: TaskItem, plannedDate: LocalDate?) {
        val current = tasksState.findTask(task.id) ?: return
        if (current.plannedDate == plannedDate) return
        applyTaskUpdate(
            previous = current,
            updated = current.copy(plannedDate = plannedDate),
            successMessage = "Task rescheduled.",
            restore = { it.copy(plannedDate = current.plannedDate) }
        )
    }

    fun deleteTask(task: TaskItem) {
        snackbarScope.launch {
            if (tasksState.deleteTaskAndWait(task.id)) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                snackbarHostState.showSnackbar("Task deleted.")
            }
        }
    }

    // One-shot entrance flag so switching tabs does not replay initial Home entrance.
    val isPreview = LocalInspectionMode.current
    var hasHomeEntered by rememberSaveable { mutableStateOf(isPreview) }
    LaunchedEffect(Unit) {
        hasHomeEntered = true
    }

    val syncedHomeState = initialState.copy(
        tasks = tasksState.tasks,
        selectedDestination = selectedDestination,
        showCompletedTasks = showCompletedTasks,
        isFlowSheetOpen = isFlowSheetOpen,
        selectedFlowMinutes = selectedFlowMinutes,
        selectedFlowEnergy = selectedFlowEnergy
    )
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()

    val navigateTo: (NavDestination) -> Unit = { destination ->
        if (destination != selectedDestination) {
            if (selectedDestination == NavDestination.SETTINGS && isPreferencesDirty) {
                pendingExitDestination = destination
            } else {
                isPreferencesDirty = false
                pendingExitDestination = null
                selectedDestinationName = destination.name
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            containerColor = colors.background,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(
                        bottom = WindowInsets.navigationBars.asPaddingValues()
                            .calculateBottomPadding() + FloatingNavClearance
                    )
                ) { data ->
                    Snackbar(
                        action = data.visuals.actionLabel?.let { label ->
                            {
                                TextButton(onClick = data::performAction) {
                                    Text(label, color = colors.brandPrimaryText)
                                }
                            }
                        },
                        dismissAction = if (data.visuals.withDismissAction) {
                            {
                                TextButton(onClick = data::dismiss) {
                                    Text("Dismiss", color = colors.textSecondary)
                                }
                            }
                        } else null,
                        shape = RoundedCornerShape(16.dp),
                        containerColor = colors.surfacePrimary,
                        contentColor = colors.textPrimary
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = DayloopIcons.Check,
                                contentDescription = null,
                                tint = colors.brandPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = data.visuals.message,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val scrollBottomClearance = navBarBottomPadding + FloatingNavClearance

            AnimatedContent(
                targetState = selectedDestination,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(DayloopMotion.fastSpec(true)) togetherWith
                            fadeOut(DayloopMotion.fastSpec(true))
                    } else {
                        val movingRight = targetState.ordinal > this.initialState.ordinal
                        val enterOffset = if (movingRight) 28 else -28
                        val exitOffset = if (movingRight) -20 else 20
                        (fadeIn(DayloopMotion.spec(DayloopMotion.MediumDuration)) +
                            slideInHorizontally(DayloopMotion.spec(DayloopMotion.MediumDuration)) { enterOffset }) togetherWith
                            (fadeOut(DayloopMotion.fastSpec()) +
                                slideOutHorizontally(DayloopMotion.fastSpec()) { exitOffset })
                    }
                },
                label = "destination_transition"
            ) { destination ->
                when (destination) {
                    NavDestination.HOME -> {
                        HomeDashboardContent(
                            uiState = syncedHomeState,
                            hasEntered = hasHomeEntered,
                            reducedMotion = reducedMotion,
                            topInsetPadding = innerPadding,
                            bottomClearance = scrollBottomClearance,
                            previewTime = previewTime,
                            previewDate = previewDate,
                            dailyProgressMilestone = dailyProgressMilestone,
                            dailyProgressMilestoneEvent = dailyProgressMilestoneEvent,
                            onSettingsClick = { navigateTo(NavDestination.SETTINGS) },
                            onFindNextTaskClick = { isFlowSheetOpen = true },
                            onToggleTask = { task ->
                                changeTaskStatus(
                                    task,
                                    if (task.isCompleted) TaskStatus.TODO else TaskStatus.COMPLETED
                                )
                            },
                            onOpenTaskDetail = { selectedDetailTask = it },
                            onRescheduleTask = { rescheduleTaskTarget = it },
                            onToggleSubtask = { task, subtaskId ->
                                tasksState.toggleSubtask(task.id, subtaskId)
                            },
                            onToggleCompletedVisibility = { showCompletedTasks = !showCompletedTasks },
                            onViewAllTasksClick = { navigateTo(NavDestination.TASKS) },
                            onQuickAddClick = { isHomeEditorOpen = true },
                            onOpenPlannerClick = { navigateTo(NavDestination.PLANNER) }
                        )
                    }

                    NavDestination.TASKS -> {
                        TasksScreen(
                            tasksState = tasksState,
                            topPadding = innerPadding.calculateTopPadding(),
                            bottomClearance = scrollBottomClearance,
                            onTaskStatusChanged = ::changeTaskStatus,
                            onTaskRescheduled = ::rescheduleTask,
                            onTaskDeleted = ::deleteTask,
                            onTaskSaved = { isEditing ->
                                snackbarScope.launch {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                    snackbarHostState.showSnackbar(
                                        if (isEditing) {
                                            "Task updated successfully."
                                        } else {
                                            "Task added successfully."
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.consumeWindowInsets(innerPadding)
                        )
                    }

                    NavDestination.PLANNER -> {
                        PlannerScreen(
                            tasksState = tasksState,
                            topPadding = innerPadding.calculateTopPadding(),
                            bottomClearance = scrollBottomClearance,
                            onTaskStatusChanged = ::changeTaskStatus,
                            onTaskRescheduled = ::rescheduleTask,
                            onTaskDeleted = ::deleteTask,
                            onTaskSaved = { isEditing ->
                                snackbarScope.launch {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                    snackbarHostState.showSnackbar(
                                        if (isEditing) {
                                            "Task updated successfully."
                                        } else {
                                            "Task added successfully."
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.consumeWindowInsets(innerPadding)
                        )
                    }

                    NavDestination.INSIGHTS -> {
                        ReflectionLoopScreen(
                            repository = reflectionRepository,
                            topPadding = innerPadding.calculateTopPadding(),
                            bottomClearance = scrollBottomClearance,
                            onOpenTasks = { navigateTo(NavDestination.TASKS) },
                            modifier = Modifier.consumeWindowInsets(innerPadding)
                        )
                    }

                    NavDestination.SETTINGS -> SettingsScreen(
                        themeMode = themeMode,
                        themePreferenceError = themePreferenceError,
                        onThemeModeChange = onThemeModeChange,
                        userPreferences = userPreferences,
                        userPreferencesError = userPreferencesError,
                        onWeekStartChange = onWeekStartChange,
                        onTimeFormatChange = onTimeFormatChange,
                        onDateFormatChange = onDateFormatChange,
                        onDefaultTaskDurationChange = onDefaultTaskDurationChange,
                        onSavePreferences = onSaveUserPreferences,
                        onPreferencesDirtyChange = { dirty ->
                            isPreferencesDirty = dirty
                            if (!dirty) pendingExitDestination = null
                        },
                        pendingExitAction = pendingExitDestination?.let { destination ->
                            {
                                isPreferencesDirty = false
                                pendingExitDestination = null
                                selectedDestinationName = destination.name
                            }
                        },
                        onCancelPendingExit = { pendingExitDestination = null },
                        deadlineAlertsEnabled = deadlineAlertsEnabled,
                        taskRemindersEnabled = taskRemindersEnabled,
                        notificationPreferenceError = notificationPreferenceReadError ||
                            tasksState.notificationPreferenceError,
                        reminderExactAlarmPermissionError = tasksState.reminderPermissionError,
                        deadlineExactAlarmPermissionError =
                            tasksState.deadlineAlertPermissionError,
                        onTaskRemindersEnabledChange = tasksState::updateTaskRemindersEnabled,
                        onDeadlineAlertsEnabledChange = tasksState::updateDeadlineAlertsEnabled,
                        onBackHome = { navigateTo(NavDestination.HOME) },
                        topPadding = innerPadding.calculateTopPadding(),
                        bottomClearance = scrollBottomClearance,
                        modifier = Modifier.consumeWindowInsets(innerPadding)
                    )
                }
            }
        }

        StatusBarProtection(
            color = colors.background,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        BottomFloatingFade(
            color = colors.background,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        DayloopBottomBar(
            selectedDestination = selectedDestination,
            onDestinationSelected = navigateTo,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (isFlowSheetOpen) {
        FlowEngineSheet(
            tasks = tasksState.tasks,
            initialMinutes = selectedFlowMinutes,
            initialEnergy = selectedFlowEnergy,
            onStartFocusSession = { task, minutes ->
                selectedFlowMinutes = minutes
                activeFocusMinutes = minutes
                activeFocusTask = task
            },
            onViewTaskDetails = { task ->
                selectedDetailTask = task
            },
            onAddTask = {
                navigateTo(NavDestination.TASKS)
            },
            onDismiss = { isFlowSheetOpen = false }
        )
    }

    val currentFocusTask = activeFocusTask
    if (currentFocusTask != null) {
        FocusSessionDialog(
            task = currentFocusTask,
            sessionMinutes = activeFocusMinutes,
            onCompleteTask = { taskId, actualDurationMinutes ->
                tasksState.findTask(taskId)?.let { task ->
                    changeTaskStatus(task, TaskStatus.COMPLETED, actualDurationMinutes)
                }
            },
            onToggleSubtask = { taskId, subId ->
                tasksState.toggleSubtask(taskId, subId)
            },
            onFinishSession = {
                activeFocusTask = null
            }
        )
    }

    val currentDetailTask = selectedDetailTask
    if (currentDetailTask != null) {
        TaskDetailSheet(
            task = currentDetailTask,
            onStatusChange = { newStatus -> changeTaskStatus(currentDetailTask, newStatus) },
            onToggleSubtask = { subId -> tasksState.toggleSubtask(currentDetailTask.id, subId) },
            onEditClick = {
                homeEditingTask = currentDetailTask
                selectedDetailTask = null
                isHomeEditorOpen = true
            },
            onPlannedDateChange = { plannedDate ->
                rescheduleTask(currentDetailTask, plannedDate)
            },
            onLoadReminders = tasksState::getTaskReminders,
            onDeleteConfirm = {
                deleteTask(currentDetailTask)
                selectedDetailTask = null
            },
            onDismiss = { selectedDetailTask = null }
        )
    }

    if (isHomeEditorOpen) {
        TaskEditorSheet(
            existingTask = homeEditingTask,
            onSave = tasksState::saveTask,
            onLoadReminders = tasksState::getTaskReminders,
            onTaskSaved = { isEditing ->
                snackbarScope.launch {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                    snackbarHostState.showSnackbar(
                        if (isEditing) "Task updated successfully." else "Task added successfully."
                    )
                }
            },
            onDismiss = {
                isHomeEditorOpen = false
                homeEditingTask = null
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
                rescheduleTask(task, date)
                rescheduleTaskTarget = null
            },
            onDismiss = { rescheduleTaskTarget = null }
        )
    }
}

@Composable
private fun HomeDashboardContent(
    uiState: DashboardUiState,
    hasEntered: Boolean,
    reducedMotion: Boolean,
    topInsetPadding: PaddingValues,
    bottomClearance: Dp,
    previewTime: LocalTime?,
    previewDate: LocalDate?,
    dailyProgressMilestone: Int,
    dailyProgressMilestoneEvent: Int,
    onSettingsClick: () -> Unit,
    onFindNextTaskClick: () -> Unit,
    onToggleTask: (TaskItem) -> Unit,
    onOpenTaskDetail: (TaskItem) -> Unit,
    onRescheduleTask: (TaskItem) -> Unit,
    onToggleSubtask: (TaskItem, String) -> Unit,
    onToggleCompletedVisibility: () -> Unit,
    onViewAllTasksClick: () -> Unit,
    onQuickAddClick: () -> Unit,
    onOpenPlannerClick: () -> Unit
) {
    val fallbackTime = remember { LocalTime.now() }
    val fallbackDate = remember { LocalDate.now() }
    val today = LocalDate.now()
    val todayTasks = uiState.tasks.filter { it.plannedDate == today }
    val dateFormat = LocalDayloopUserPreferences.current.dateFormat
    val recommendation = remember(
        uiState.tasks,
        uiState.selectedFlowMinutes,
        uiState.selectedFlowEnergy,
        dateFormat
    ) {
        FlowEngine.recommendTasks(
            tasks = uiState.tasks,
            availableMinutes = uiState.selectedFlowMinutes,
            currentEnergy = uiState.selectedFlowEnergy,
            dateFormat = dateFormat
        ).firstOrNull()
    }

    AnimatedVisibility(
        visible = hasEntered,
        modifier = Modifier.fillMaxSize(),
        enter = fadeIn(
            DayloopMotion.entranceSpec(reducedMotion = reducedMotion)
        ) + slideInVertically(
            animationSpec = DayloopMotion.entranceSpec(reducedMotion = reducedMotion),
            initialOffsetY = { if (reducedMotion) 0 else it / 40 }
        ),
        label = "home_dashboard_enter"
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(topInsetPadding)
                .verticalScroll(rememberScrollState())
                .padding(top = topInsetPadding.calculateTopPadding() + 14.dp)
                .padding(bottom = bottomClearance)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.Top
        ) {
            DashboardHeader(
                onSettingsClick = onSettingsClick,
                onQuickAddClick = onQuickAddClick,
                currentTime = previewTime ?: fallbackTime,
                currentDate = previewDate ?: fallbackDate
            )

            Spacer(modifier = Modifier.height(16.dp))

            FlowEngineCard(
                pendingTaskCount = uiState.remainingCount,
                recommendation = recommendation,
                availableMinutes = uiState.selectedFlowMinutes,
                currentEnergy = uiState.selectedFlowEnergy,
                onFindNextTaskClick = onFindNextTaskClick
            )

            Spacer(modifier = Modifier.height(26.dp))

            DailyProgressSection(
                completedCount = todayTasks.count { it.isCompleted },
                totalCount = todayTasks.size,
                remainingMinutes = todayTasks.filterNot { it.isCompleted }
                    .sumOf { it.durationMinutes },
                milestonePercent = dailyProgressMilestone,
                milestoneEventId = dailyProgressMilestoneEvent
            )

            Spacer(modifier = Modifier.height(28.dp))

            TaskListSection(
                incompleteTasks = uiState.incompleteTasks,
                completedTasks = uiState.completedTasks,
                showCompleted = uiState.showCompletedTasks,
                onToggleTask = onToggleTask,
                onOpenTaskDetail = onOpenTaskDetail,
                onRescheduleTask = onRescheduleTask,
                onToggleSubtask = onToggleSubtask,
                onToggleCompletedVisibility = onToggleCompletedVisibility,
                onViewAllClick = onViewAllTasksClick
            )

            Spacer(modifier = Modifier.height(22.dp))

            UpcomingDeadlinesSection(
                tasks = uiState.tasks,
                onOpenPlanner = onOpenPlannerClick
            )
        }
    }
}

@Composable
private fun StatusBarProtection(
    color: Color,
    modifier: Modifier = Modifier
) {
    val topHeight = with(LocalDensity.current) {
        (WindowInsets.statusBars.getTop(this) * 1.15f).toDp()
    }
    if (topHeight > 0.dp) {
        Spacer(
            modifier = modifier
                .fillMaxWidth()
                .height(topHeight)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            color.copy(alpha = 0.96f),
                            color.copy(alpha = 0.70f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
private fun BottomFloatingFade(
    color: Color,
    modifier: Modifier = Modifier
) {
    val navBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(navBarHeight + 56.dp)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        color.copy(alpha = 0.85f),
                        color
                    )
                )
            )
    )
}

@Preview(
    name = "DAYLOOP Home (Light)",
    device = Devices.PHONE,
    showSystemUi = true
)
@Composable
private fun DayloopHomeLightPreview() {
    DAYLOOPTheme(darkTheme = false) {
        DayloopHomeScreen(
            previewTime = LocalTime.of(14, 30),
            previewDate = LocalDate.of(2026, 12, 25)
        )
    }
}

@Preview(
    name = "DAYLOOP Home (Dark)",
    device = Devices.PHONE,
    showSystemUi = true
)
@Composable
private fun DayloopHomeDarkPreview() {
    DAYLOOPTheme(darkTheme = true) {
        DayloopHomeScreen(
            previewTime = LocalTime.of(19, 15),
            previewDate = LocalDate.of(2026, 12, 25)
        )
    }
}
