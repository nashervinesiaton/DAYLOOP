package com.nash.dayloop.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
abstract class TaskDao {
    @Insert
    abstract suspend fun insertTask(task: TaskEntity)

    @Insert
    abstract suspend fun insertTasks(tasks: List<TaskEntity>)

    @Insert
    abstract suspend fun insertActivities(activities: List<TaskActivityEntity>)

    @Update
    abstract suspend fun updateTaskRecord(task: TaskEntity): Int

    @Query("DELETE FROM tasks WHERE id = :taskId")
    abstract suspend fun deleteTaskById(taskId: String)

    @Query("DELETE FROM tasks WHERE id IN (:taskIds)")
    abstract suspend fun deleteTasksByIds(taskIds: List<String>): Int

    @Query("DELETE FROM task_activities WHERE id IN (:activityIds)")
    abstract suspend fun deleteActivitiesByIds(activityIds: List<String>): Int

    @Query("SELECT COUNT(*) FROM tasks WHERE id IN (:taskIds)")
    abstract suspend fun countTasksByIds(taskIds: List<String>): Int

    @Query("SELECT COUNT(*) FROM task_activities WHERE id IN (:activityIds)")
    abstract suspend fun countActivitiesByIds(activityIds: List<String>): Int

    @Query("SELECT * FROM tasks ORDER BY rowid DESC")
    abstract suspend fun getAllTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks ORDER BY rowid DESC")
    abstract fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    abstract suspend fun getTaskById(taskId: String): TaskEntity?

    @Query("SELECT * FROM tasks WHERE status = :status ORDER BY rowid DESC")
    abstract fun observeTasksByStatus(status: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE plannedDateEpochDay = :plannedDateEpochDay ORDER BY rowid DESC")
    abstract fun observeTasksByPlannedDate(plannedDateEpochDay: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE deadlineEpochDay = :deadlineEpochDay ORDER BY rowid DESC")
    abstract fun observeTasksByDeadline(deadlineEpochDay: Long): Flow<List<TaskEntity>>

    @Insert
    abstract suspend fun insertActivity(activity: TaskActivityEntity)

    @Transaction
    open suspend fun insertTaskAndRecordCompletion(task: TaskEntity) {
        val now = System.currentTimeMillis()
        val savedTask = if (task.status == "COMPLETED") {
            task.copy(completedAtEpochMillis = now)
        } else {
            task
        }
        insertTask(savedTask)
        if (task.status == "COMPLETED") {
            insertActivity(
                TaskActivityEntity(
                    id = UUID.randomUUID().toString(),
                    taskId = savedTask.id,
                    taskTitle = savedTask.title,
                    type = "COMPLETED",
                    occurredAtEpochMillis = now,
                    fromStatus = null,
                    toStatus = savedTask.status,
                    previousPlannedDateEpochDay = null,
                    plannedDateEpochDay = null,
                    estimatedDurationMinutes = savedTask.durationMinutes,
                    actualDurationMinutes = savedTask.actualDurationMinutes
                )
            )
        }
    }

    @Query("SELECT * FROM task_activities WHERE taskId = :taskId ORDER BY occurredAtEpochMillis, id")
    abstract suspend fun getActivitiesForTask(taskId: String): List<TaskActivityEntity>

    @Query("SELECT * FROM task_activities WHERE taskId = :taskId ORDER BY occurredAtEpochMillis, id")
    abstract fun observeActivitiesForTask(taskId: String): Flow<List<TaskActivityEntity>>

    @Query("SELECT * FROM task_activities ORDER BY occurredAtEpochMillis, id")
    abstract suspend fun getAllActivities(): List<TaskActivityEntity>

    @Query("SELECT * FROM task_activities ORDER BY occurredAtEpochMillis, id")
    abstract fun observeAllActivities(): Flow<List<TaskActivityEntity>>

    @Query("SELECT * FROM database_metadata WHERE id = 1 LIMIT 1")
    abstract suspend fun getDatabaseMetadata(): DatabaseMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertDatabaseMetadata(metadata: DatabaseMetadataEntity)

    @Transaction
    open suspend fun replaceDemoRecords(
        demoTaskIds: List<String>,
        demoActivityIds: List<String>,
        tasks: List<TaskEntity>,
        activities: List<TaskActivityEntity>
    ) {
        deleteActivitiesByIds(demoActivityIds)
        deleteTasksByIds(demoTaskIds)
        if (tasks.isNotEmpty()) insertTasks(tasks)
        if (activities.isNotEmpty()) insertActivities(activities)
    }

    @Transaction
    open suspend fun clearDemoRecords(
        demoTaskIds: List<String>,
        demoActivityIds: List<String>
    ) {
        deleteActivitiesByIds(demoActivityIds)
        deleteTasksByIds(demoTaskIds)
    }

    @Transaction
    open suspend fun updateTaskAndRecordActivity(updatedTask: TaskEntity): List<String> {
        val existingTask = getTaskById(updatedTask.id) ?: return emptyList()
        val now = System.currentTimeMillis()
        val recordedActivityIds = mutableListOf<String>()
        val isNewlyCompleted = updatedTask.status == "COMPLETED" &&
            existingTask.status != "COMPLETED"
        val isIncomplete = updatedTask.status != "COMPLETED"
        val savedTask = updatedTask.copy(
            completedAtEpochMillis = when {
                isNewlyCompleted -> now
                isIncomplete -> null
                else -> existingTask.completedAtEpochMillis
            },
            actualDurationMinutes = when {
                isIncomplete -> null
                updatedTask.actualDurationMinutes != null -> updatedTask.actualDurationMinutes
                else -> existingTask.actualDurationMinutes
            }
        )
        if (updateTaskRecord(savedTask) == 0) return emptyList()

        if (existingTask.status != savedTask.status) {
            val activityId = UUID.randomUUID().toString()
            insertActivity(
                TaskActivityEntity(
                    id = activityId,
                    taskId = savedTask.id,
                    taskTitle = savedTask.title,
                    type = if (isNewlyCompleted) "COMPLETED" else "STATUS_CHANGED",
                    occurredAtEpochMillis = now,
                    fromStatus = existingTask.status,
                    toStatus = savedTask.status,
                    previousPlannedDateEpochDay = null,
                    plannedDateEpochDay = null,
                    estimatedDurationMinutes = savedTask.durationMinutes,
                    actualDurationMinutes = savedTask.actualDurationMinutes.takeIf { isNewlyCompleted }
                )
            )
            recordedActivityIds += activityId
        }

        if (existingTask.plannedDateEpochDay != savedTask.plannedDateEpochDay) {
            val isPostponed = existingTask.plannedDateEpochDay != null &&
                savedTask.plannedDateEpochDay != null &&
                savedTask.plannedDateEpochDay > existingTask.plannedDateEpochDay
            val activityId = UUID.randomUUID().toString()
            insertActivity(
                TaskActivityEntity(
                    id = activityId,
                    taskId = savedTask.id,
                    taskTitle = savedTask.title,
                    type = if (isPostponed) "POSTPONED" else "RESCHEDULED",
                    occurredAtEpochMillis = now,
                    fromStatus = null,
                    toStatus = null,
                    previousPlannedDateEpochDay = existingTask.plannedDateEpochDay,
                    plannedDateEpochDay = savedTask.plannedDateEpochDay,
                    estimatedDurationMinutes = savedTask.durationMinutes,
                    actualDurationMinutes = null
                )
            )
            recordedActivityIds += activityId
        }
        return recordedActivityIds
    }

    @Transaction
    open suspend fun undoTaskUpdate(task: TaskEntity, activityIds: List<String>) {
        if (getTaskById(task.id) == null) return
        if (updateTaskRecord(task) > 0 && activityIds.isNotEmpty()) {
            deleteActivitiesByIds(activityIds)
        }
    }

    @Transaction
    open suspend fun seedSampleTasksOnce(sampleTasks: List<TaskEntity>) {
        if (getDatabaseMetadata() != null) return
        if (getAllTasks().isEmpty()) insertTasks(sampleTasks)
        insertDatabaseMetadata(DatabaseMetadataEntity())
    }
}
