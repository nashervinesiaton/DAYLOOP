package com.nash.dayloop.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class TaskReminderDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(reminder: TaskReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertAll(reminders: List<TaskReminderEntity>)

    @Query("SELECT * FROM task_reminders WHERE id = :reminderId LIMIT 1")
    abstract suspend fun getById(reminderId: String): TaskReminderEntity?

    @Query("SELECT * FROM task_reminders WHERE taskId = :taskId ORDER BY scheduledAtEpochMillis")
    abstract suspend fun getForTask(taskId: String): List<TaskReminderEntity>

    @Query("SELECT * FROM task_reminders WHERE taskId IN (:taskIds)")
    abstract suspend fun getForTasks(taskIds: List<String>): List<TaskReminderEntity>

    @Query("SELECT * FROM task_reminders WHERE taskId = :taskId ORDER BY scheduledAtEpochMillis")
    abstract fun observeForTask(taskId: String): Flow<List<TaskReminderEntity>>

    @Query(
        "SELECT * FROM task_reminders WHERE isActive = 1 AND scheduledAtEpochMillis > :nowEpochMillis ORDER BY scheduledAtEpochMillis"
    )
    abstract suspend fun getPending(nowEpochMillis: Long): List<TaskReminderEntity>

    @Query("SELECT * FROM task_reminders WHERE isActive = 1 ORDER BY scheduledAtEpochMillis")
    abstract suspend fun getActive(): List<TaskReminderEntity>

    @Query("DELETE FROM task_reminders WHERE id = :reminderId")
    abstract suspend fun delete(reminderId: String)

    @Query("DELETE FROM task_reminders WHERE taskId = :taskId")
    abstract suspend fun deleteForTask(taskId: String)

    @Query("UPDATE task_reminders SET isActive = 0 WHERE taskId = :taskId AND isActive = 1")
    abstract suspend fun deactivateForTask(taskId: String)

    @Query("UPDATE task_reminders SET isActive = :isActive WHERE id = :reminderId")
    abstract suspend fun setActive(reminderId: String, isActive: Boolean)

    @Transaction
    open suspend fun replaceForTask(taskId: String, reminders: List<TaskReminderEntity>) {
        deleteForTask(taskId)
        if (reminders.isNotEmpty()) upsertAll(reminders)
    }

    @Transaction
    open suspend fun updateScheduledTime(reminder: TaskReminderEntity) {
        upsert(reminder)
    }
}
