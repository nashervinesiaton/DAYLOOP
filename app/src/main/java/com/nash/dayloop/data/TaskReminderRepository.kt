package com.nash.dayloop.data

import com.nash.dayloop.data.local.TaskReminderDao
import com.nash.dayloop.data.local.TaskReminderEntity
import kotlinx.coroutines.flow.Flow

class TaskReminderRepository(private val reminderDao: TaskReminderDao) {
    fun observeForTask(taskId: String): Flow<List<TaskReminderEntity>> =
        reminderDao.observeForTask(taskId)

    suspend fun getForTask(taskId: String): List<TaskReminderEntity> =
        reminderDao.getForTask(taskId)

    suspend fun getPending(nowEpochMillis: Long): List<TaskReminderEntity> =
        reminderDao.getPending(nowEpochMillis)

    suspend fun getActive(): List<TaskReminderEntity> =
        reminderDao.getActive()

    suspend fun getById(reminderId: String): TaskReminderEntity? =
        reminderDao.getById(reminderId)

    suspend fun replaceForTask(taskId: String, reminders: List<TaskReminderEntity>) =
        reminderDao.replaceForTask(taskId, reminders)

    suspend fun update(reminder: TaskReminderEntity) =
        reminderDao.updateScheduledTime(reminder)

    suspend fun deactivateForTask(taskId: String) =
        reminderDao.deactivateForTask(taskId)

    suspend fun setActive(reminderId: String, isActive: Boolean) =
        reminderDao.setActive(reminderId, isActive)

    suspend fun delete(reminderId: String) =
        reminderDao.delete(reminderId)
}
