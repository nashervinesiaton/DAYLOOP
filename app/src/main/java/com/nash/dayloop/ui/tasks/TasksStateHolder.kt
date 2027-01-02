package com.nash.dayloop.ui.tasks

import android.content.Context
import android.util.Log
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.nash.dayloop.data.TaskRepository
import com.nash.dayloop.data.TaskReminderRepository
import com.nash.dayloop.data.DeadlineAlertRepository
import com.nash.dayloop.data.local.DayloopDatabase
import com.nash.dayloop.data.deadlines.DeadlineAlertCoordinator
import com.nash.dayloop.data.deadlines.DeadlineAlertSettings
import com.nash.dayloop.data.reminders.ReminderScheduler
import com.nash.dayloop.data.reminders.TaskReminderCoordinator
import com.nash.dayloop.data.reminders.TaskReminderDraft
import com.nash.dayloop.data.reminders.TaskReminderInput
import com.nash.dayloop.data.reminders.TaskReminderSaveResult
import com.nash.dayloop.data.reminders.toInput
import com.nash.dayloop.data.settings.NotificationPreferences
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskPriority
import com.nash.dayloop.ui.model.TaskSortOption
import com.nash.dayloop.ui.model.TaskStatus
import com.nash.dayloop.ui.model.TaskStatusFilter
import com.nash.dayloop.ui.model.sampleDashboardTasks
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

@Immutable
data class TasksFilterState(
    val searchQuery: String = "",
    val statusFilter: TaskStatusFilter = TaskStatusFilter.ALL,
    val categoryFilter: String? = null,
    val priorityFilter: TaskPriority? = null,
    val sortOption: TaskSortOption = TaskSortOption.PRIORITY
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            statusFilter != TaskStatusFilter.ALL ||
            categoryFilter != null ||
            priorityFilter != null
}

/**
 * Shared task state for Home, Tasks, Planner, and Flow surfaces.
 */
class DayloopTasksStateHolder(
    initialTasks: List<TaskItem> = sampleDashboardTasks(),
    val taskRepository: TaskRepository? = null,
    private val taskReminderRepository: TaskReminderRepository? = null,
    private val reminderCoordinator: TaskReminderCoordinator? = null,
    private val deadlineAlertCoordinator: DeadlineAlertCoordinator? = null,
    private val notificationPreferences: NotificationPreferences? = null,
    private val coroutineScope: CoroutineScope? = null
) {
    private val initialization = CompletableDeferred<Unit>()
    private val notificationSettingsMutex = Mutex()

    var tasks by mutableStateOf(initialTasks)
        private set

    var storageError by mutableStateOf(false)
        private set

    var reminderPermissionError by mutableStateOf(false)
        private set

    var deadlineAlertPermissionError by mutableStateOf(false)
        private set

    var notificationPreferenceError by mutableStateOf(false)
        private set

    var filterState by mutableStateOf(TasksFilterState())
        private set

    val incompleteTasks: List<TaskItem>
        get() = tasks.filterNot { it.isCompleted }

    val completedTasks: List<TaskItem>
        get() = tasks.filter { it.isCompleted }

    fun filteredTasks(): List<TaskItem> {
        val query = filterState.searchQuery.trim().lowercase()

        val matches = tasks.filter { task ->
            val statusMatches = when (filterState.statusFilter) {
                TaskStatusFilter.ALL -> true
                TaskStatusFilter.TODO -> task.status == TaskStatus.TODO
                TaskStatusFilter.IN_PROGRESS -> task.status == TaskStatus.IN_PROGRESS
                TaskStatusFilter.COMPLETED -> task.status == TaskStatus.COMPLETED
            }
            val priorityMatches = filterState.priorityFilter == null ||
                task.priority == filterState.priorityFilter
            val categoryMatches = filterState.categoryFilter == null ||
                task.category.trim().equals(filterState.categoryFilter, ignoreCase = true)
            val queryMatches = query.isEmpty() ||
                task.title.lowercase().contains(query) ||
                task.description.lowercase().contains(query) ||
                task.category.lowercase().contains(query)

            statusMatches && priorityMatches && categoryMatches && queryMatches
        }

        val comparator = when (filterState.sortOption) {
            TaskSortOption.PRIORITY -> compareBy<TaskItem> { it.isCompleted }
                .thenByDescending { it.priority.rank }
                .thenBy { it.deadline ?: LocalDate.MAX }
            TaskSortOption.DEADLINE -> compareBy<TaskItem> { it.isCompleted }
                .thenBy { it.deadline ?: LocalDate.MAX }
                .thenByDescending { it.priority.rank }
            TaskSortOption.PLANNED_DATE -> compareBy<TaskItem> { it.isCompleted }
                .thenBy { it.plannedDate ?: LocalDate.MAX }
                .thenByDescending { it.priority.rank }
            TaskSortOption.DURATION -> compareBy<TaskItem> { it.isCompleted }
                .thenBy { it.durationMinutes }
                .thenByDescending { it.priority.rank }
            TaskSortOption.TITLE -> compareBy<TaskItem> { it.isCompleted }
                .thenBy { it.title.lowercase() }
        }

        return matches.sortedWith(comparator)
    }

    fun updateSearchQuery(query: String) {
        filterState = filterState.copy(searchQuery = query)
    }

    fun updateStatusFilter(filter: TaskStatusFilter) {
        filterState = filterState.copy(statusFilter = filter)
    }

    fun updateCategoryFilter(category: String?) {
        filterState = filterState.copy(
            categoryFilter = category?.takeIf { it.isNotBlank() }
        )
    }

    fun updatePriorityFilter(priority: TaskPriority?) {
        filterState = filterState.copy(priorityFilter = priority)
    }

    fun updateSortOption(option: TaskSortOption) {
        filterState = filterState.copy(sortOption = option)
    }

    fun clearFilters() {
        filterState = TasksFilterState(sortOption = filterState.sortOption)
    }

    fun clearReminderPermissionError() {
        reminderPermissionError = false
        deadlineAlertPermissionError = false
    }

    fun addTask(task: TaskItem) {
        if (taskRepository != null) {
            persist { insertTask(task) }
        } else {
            tasks = listOf(task) + tasks
        }
    }

    fun updateTask(updated: TaskItem) {
        if (taskRepository != null) {
            persist {
                val previous = getTaskById(updated.id)
                updateTask(updated)
                if (previous != null) {
                    val remindersSaved = reminderCoordinator?.onTaskUpdated(previous, updated) != false
                    val deadlineAlertsSaved = deadlineAlertCoordinator?.saveForTask(updated) != false
                    reminderPermissionError = !remindersSaved
                    deadlineAlertPermissionError = !deadlineAlertsSaved
                }
            }
        } else {
            tasks = tasks.map { existing ->
                if (existing.id == updated.id) updated else existing
            }
        }
    }

    suspend fun updateTaskAndWait(updated: TaskItem): List<String>? {
        storageError = false
        val repository = taskRepository
        if (repository == null) {
            if (tasks.none { it.id == updated.id }) return null
            tasks = tasks.map { current -> if (current.id == updated.id) updated else current }
            return emptyList()
        }

        return try {
            initialization.await()
            val previous = repository.getTaskById(updated.id) ?: return null
            val activityIds = repository.updateTaskForUndo(updated)
            val remindersSaved = reminderCoordinator?.onTaskUpdated(previous, updated) != false
            val deadlineAlertsSaved = deadlineAlertCoordinator?.saveForTask(updated) != false
            reminderPermissionError = !remindersSaved
            deadlineAlertPermissionError = !deadlineAlertsSaved
            storageError = false
            activityIds
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e("DayloopTasks", "Unable to save task changes to the local database", exception)
            storageError = true
            null
        }
    }

    suspend fun undoTaskUpdate(updated: TaskItem, activityIds: List<String>): Boolean {
        val repository = taskRepository
        if (repository == null) {
            if (tasks.none { it.id == updated.id }) return false
            tasks = tasks.map { current -> if (current.id == updated.id) updated else current }
            return true
        }

        return try {
            initialization.await()
            val previous = repository.getTaskById(updated.id) ?: return false
            repository.undoTaskUpdate(updated, activityIds)
            val remindersSaved = reminderCoordinator?.onTaskUpdated(previous, updated) != false
            val deadlineAlertsSaved = deadlineAlertCoordinator?.saveForTask(updated) != false
            reminderPermissionError = !remindersSaved
            deadlineAlertPermissionError = !deadlineAlertsSaved
            storageError = false
            true
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e("DayloopTasks", "Unable to undo task changes in the local database", exception)
            storageError = true
            false
        }
    }

    suspend fun deleteTaskAndWait(taskId: String): Boolean {
        storageError = false
        val repository = taskRepository
        if (repository == null) {
            val existed = tasks.any { it.id == taskId }
            tasks = tasks.filterNot { it.id == taskId }
            return existed
        }

        return try {
            initialization.await()
            if (repository.getTaskById(taskId) == null) return false
            reminderCoordinator?.cancelForTask(taskId)
            deadlineAlertCoordinator?.cancelForTask(taskId)
            repository.deleteTask(taskId)
            storageError = false
            true
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e("DayloopTasks", "Unable to delete task from the local database", exception)
            storageError = true
            false
        }
    }

    fun deleteTask(taskId: String) {
        if (taskRepository != null) {
            persist {
                reminderCoordinator?.cancelForTask(taskId)
                deadlineAlertCoordinator?.cancelForTask(taskId)
                deleteTask(taskId)
            }
        } else {
            tasks = tasks.filterNot { it.id == taskId }
        }
    }

    fun toggleTaskCompletion(taskId: String) {
        val task = findTask(taskId) ?: return
        val nextStatus = if (task.isCompleted) TaskStatus.TODO else TaskStatus.COMPLETED
        updateTaskStatus(taskId, nextStatus)
    }

    fun updateTaskStatus(
        taskId: String,
        status: TaskStatus,
        actualDurationMinutes: Int? = null
    ) {
        val task = findTask(taskId) ?: return
        updateTask(
            task.copy(
                status = status,
                actualDurationMinutes = actualDurationMinutes ?: task.actualDurationMinutes
            )
        )
    }

    fun toggleSubtask(taskId: String, subtaskId: String) {
        val task = findTask(taskId) ?: return
        updateTask(
            task.copy(
                subtasks = task.subtasks.map { subtask ->
                    if (subtask.id == subtaskId) {
                        subtask.copy(isCompleted = !subtask.isCompleted)
                    } else {
                        subtask
                    }
                }
            )
        )
    }

    fun findTask(taskId: String?): TaskItem? = taskId?.let { id -> tasks.firstOrNull { it.id == id } }

    suspend fun getTaskReminders(taskId: String): List<TaskReminderInput> =
        taskReminderRepository?.getForTask(taskId)?.filter { it.isActive }?.map { it.toInput() }.orEmpty()

    fun updateDeadlineAlertsEnabled(enabled: Boolean) {
        val scope = coroutineScope ?: return
        val coordinator = deadlineAlertCoordinator ?: return
        scope.launch {
            notificationSettingsMutex.withLock {
                try {
                    initialization.await()
                    val scheduled = coordinator.setGloballyEnabled(enabled, tasks)
                    deadlineAlertPermissionError = !scheduled
                    notificationPreferenceError = false
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    Log.e("DayloopTasks", "Unable to update the global deadline alert setting", exception)
                    notificationPreferenceError = true
                }
            }
        }
    }

    fun updateTaskRemindersEnabled(enabled: Boolean) {
        val scope = coroutineScope ?: return
        val preferences = notificationPreferences ?: return
        val coordinator = reminderCoordinator ?: return
        val repository = taskRepository ?: return
        scope.launch {
            notificationSettingsMutex.withLock {
                try {
                    initialization.await()
                    preferences.setTaskRemindersEnabled(enabled)
                    val restored = if (enabled) {
                        coordinator.restorePending(
                            taskLookup = { taskId -> repository.getTaskById(taskId) }
                        )
                    } else {
                        coordinator.cancelPendingAlarms()
                        true
                    }
                    reminderPermissionError = !restored
                    notificationPreferenceError = false
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    Log.e("DayloopTasks", "Unable to update the task reminder setting", exception)
                    notificationPreferenceError = true
                }
            }
        }
    }

    suspend fun saveTask(
        task: TaskItem,
        reminders: List<TaskReminderDraft>
    ): TaskReminderSaveResult {
        val repository = taskRepository
        if (repository == null) {
            val existing = tasks.any { it.id == task.id }
            tasks = if (existing) {
                tasks.map { current -> if (current.id == task.id) task else current }
            } else {
                listOf(task) + tasks
            }
            return TaskReminderSaveResult.Saved
        }

        try {
            initialization.await()
            val validation = reminderCoordinator?.validateReminders(task, reminders)
            if (validation is TaskReminderSaveResult.Invalid) return validation
            if (repository.getTaskById(task.id) == null) {
                repository.insertTask(task)
            } else {
                repository.updateTask(task)
            }
            val reminderResult = reminderCoordinator?.saveReminders(task, reminders)
                ?: TaskReminderSaveResult.Saved
            val deadlineAlertsSaved = deadlineAlertCoordinator?.saveForTask(task) != false
            storageError = false
            return if (
                reminderResult == TaskReminderSaveResult.ExactAlarmPermissionRequired ||
                !deadlineAlertsSaved
            ) {
                TaskReminderSaveResult.ExactAlarmPermissionRequired
            } else {
                reminderResult
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e("DayloopTasks", "Unable to save task and reminders", exception)
            storageError = true
            throw exception
        }
    }

    suspend fun observePersistedTasks(initialTasks: List<TaskItem>) {
        val taskRepository = taskRepository ?: return
        try {
            taskRepository.initialize(initialTasks)
            initialization.complete(Unit)
            taskRepository.tasks.collect { persistedTasks ->
                tasks = persistedTasks
            }
        } catch (exception: CancellationException) {
            initialization.cancel(exception)
            throw exception
        } catch (exception: Exception) {
            initialization.complete(Unit)
            Log.e("DayloopTasks", "Unable to load tasks from the local database", exception)
            storageError = true
        }
    }

    private fun persist(operation: suspend TaskRepository.() -> Unit) {
        val taskRepository = taskRepository ?: return
        val scope = coroutineScope ?: return
        scope.launch {
            try {
                initialization.await()
                taskRepository.operation()
                storageError = false
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("DayloopTasks", "Unable to save task changes to the local database", exception)
                storageError = true
            }
        }
    }
}

@Composable
fun rememberDayloopTasksState(
    initialTasks: List<TaskItem> = sampleDashboardTasks()
): DayloopTasksStateHolder {
    val context: Context = LocalContext.current.applicationContext
    val isPreview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val stateHolder = remember(isPreview, context) {
        if (isPreview) {
            DayloopTasksStateHolder(initialTasks)
        } else {
            val database = DayloopDatabase.getInstance(context)
            val reminderRepository = TaskReminderRepository(database.taskReminderDao())
            val deadlineAlertRepository = DeadlineAlertRepository(database.deadlineAlertDao())
            val deadlineAlertSettings = DeadlineAlertSettings(context)
            val notificationPreferences = NotificationPreferences(context)
            DayloopTasksStateHolder(
                initialTasks = initialTasks,
                taskRepository = TaskRepository(database.taskDao()),
                taskReminderRepository = reminderRepository,
                reminderCoordinator = TaskReminderCoordinator(
                    reminderRepository,
                    ReminderScheduler(context),
                    notificationPreferences::areTaskRemindersEnabled
                ),
                deadlineAlertCoordinator = DeadlineAlertCoordinator(
                    deadlineAlertRepository,
                    ReminderScheduler(context),
                    deadlineAlertSettings
                ),
                notificationPreferences = notificationPreferences,
                coroutineScope = scope
            )
        }
    }
    LaunchedEffect(stateHolder) {
        stateHolder.observePersistedTasks(initialTasks)
    }
    return stateHolder
}
