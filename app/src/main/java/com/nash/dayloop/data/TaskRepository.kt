package com.nash.dayloop.data

import com.nash.dayloop.data.local.TaskActivityEntity
import com.nash.dayloop.data.local.TaskDao
import com.nash.dayloop.data.local.TaskEntity
import com.nash.dayloop.data.local.toEntity
import com.nash.dayloop.data.local.toTaskItem
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class TaskRepository(private val taskDao: TaskDao) {
    val tasks: Flow<List<TaskItem>> = taskDao.observeAllTasks().map { tasks ->
        tasks.map(TaskEntity::toTaskItem)
    }

    fun observeTasksByStatus(status: TaskStatus): Flow<List<TaskItem>> =
        taskDao.observeTasksByStatus(status.name).map { tasks ->
            tasks.map(TaskEntity::toTaskItem)
        }

    fun observeTasksByPlannedDate(date: LocalDate): Flow<List<TaskItem>> =
        taskDao.observeTasksByPlannedDate(date.toEpochDay()).map { tasks ->
            tasks.map(TaskEntity::toTaskItem)
        }

    fun observeTasksByDeadline(date: LocalDate): Flow<List<TaskItem>> =
        taskDao.observeTasksByDeadline(date.toEpochDay()).map { tasks ->
            tasks.map(TaskEntity::toTaskItem)
        }

    fun observeTaskActivities(taskId: String): Flow<List<TaskActivityEntity>> =
        taskDao.observeActivitiesForTask(taskId)

    fun observeAllTaskActivities(): Flow<List<TaskActivityEntity>> =
        taskDao.observeAllActivities()

    suspend fun initialize(sampleTasks: List<TaskItem>) {
        taskDao.seedSampleTasksOnce(sampleTasks.map(TaskItem::toEntity))
    }

    suspend fun insertTask(task: TaskItem) {
        taskDao.insertTaskAndRecordCompletion(task.toEntity())
    }

    suspend fun updateTask(task: TaskItem) {
        taskDao.updateTaskAndRecordActivity(task.toEntity())
    }

    suspend fun updateTaskForUndo(task: TaskItem): List<String> =
        taskDao.updateTaskAndRecordActivity(task.toEntity())

    suspend fun undoTaskUpdate(task: TaskItem, activityIds: List<String>) {
        taskDao.undoTaskUpdate(task.toEntity(), activityIds)
    }

    suspend fun deleteTask(taskId: String) {
        taskDao.deleteTaskById(taskId)
    }

    suspend fun getTasks(): List<TaskItem> =
        taskDao.getAllTasks().map(TaskEntity::toTaskItem)

    suspend fun getTaskById(taskId: String): TaskItem? =
        taskDao.getTaskById(taskId)?.toTaskItem()

    suspend fun getTaskActivities(taskId: String): List<TaskActivityEntity> =
        taskDao.getActivitiesForTask(taskId)

    suspend fun getAllTaskActivities(): List<TaskActivityEntity> =
        taskDao.getAllActivities()
}
