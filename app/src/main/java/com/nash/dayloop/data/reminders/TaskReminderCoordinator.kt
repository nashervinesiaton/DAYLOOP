package com.nash.dayloop.data.reminders

import android.util.Log
import com.nash.dayloop.data.TaskReminderRepository
import com.nash.dayloop.data.local.TaskReminderEntity
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskStatus
import java.time.ZoneId

sealed interface TaskReminderSaveResult {
    data object Saved : TaskReminderSaveResult
    data object ExactAlarmPermissionRequired : TaskReminderSaveResult
    data class Invalid(val message: String) : TaskReminderSaveResult
}

class TaskReminderCoordinator(
    private val repository: TaskReminderRepository,
    private val scheduler: ReminderAlarmScheduler,
    private val taskRemindersEnabled: suspend () -> Boolean = { true }
) {
    fun validateReminders(
        task: TaskItem,
        drafts: List<TaskReminderDraft>,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): TaskReminderSaveResult = try {
        toEntities(task, drafts, nowEpochMillis)
        TaskReminderSaveResult.Saved
    } catch (exception: IllegalArgumentException) {
        TaskReminderSaveResult.Invalid(exception.message ?: "Check the reminder time.")
    }

    suspend fun saveReminders(
        task: TaskItem,
        drafts: List<TaskReminderDraft>,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): TaskReminderSaveResult {
        val reminders = when (val validation = validateReminders(task, drafts, nowEpochMillis)) {
            TaskReminderSaveResult.Saved -> toEntities(task, drafts, nowEpochMillis)
            TaskReminderSaveResult.ExactAlarmPermissionRequired -> return validation
            is TaskReminderSaveResult.Invalid -> return validation
        }

        val previous = repository.getForTask(task.id)
        val notificationsEnabled = taskRemindersEnabled()
        if (reminders.isNotEmpty() && notificationsEnabled && !scheduler.canScheduleExactAlarms()) {
            previous.forEach { scheduler.cancel(it.id) }
            repository.replaceForTask(task.id, reminders)
            return TaskReminderSaveResult.ExactAlarmPermissionRequired
        }

        repository.replaceForTask(task.id, reminders)
        previous.forEach { scheduler.cancel(it.id) }
        if (!notificationsEnabled) return TaskReminderSaveResult.Saved

        val schedulingFailure = reminders.firstNotNullOfOrNull { reminder ->
            val result = scheduler.schedule(reminder, nowEpochMillis)
            if (result == ReminderScheduleResult.SCHEDULED) null else reminder to result
        }
        if (schedulingFailure != null) {
            reminders.forEach { scheduler.cancel(it.id) }
            repository.replaceForTask(task.id, previous)
            previous.filter { it.isActive }.forEach { old ->
                val result = scheduler.schedule(old, nowEpochMillis)
                if (result != ReminderScheduleResult.SCHEDULED) {
                    Log.e(TAG, "Could not restore reminder ${old.id} after a scheduling failure: $result")
                }
            }
            return when (schedulingFailure.second) {
                ReminderScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED ->
                    TaskReminderSaveResult.ExactAlarmPermissionRequired
                ReminderScheduleResult.TIME_NOT_IN_FUTURE ->
                    TaskReminderSaveResult.Invalid("Reminder time must be in the future.")
                ReminderScheduleResult.SCHEDULED -> TaskReminderSaveResult.Saved
            }
        }
        return TaskReminderSaveResult.Saved
    }

    suspend fun onTaskUpdated(
        previousTask: TaskItem,
        updatedTask: TaskItem,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val previous = repository.getForTask(updatedTask.id)
        if (updatedTask.status == TaskStatus.COMPLETED) {
            repository.replaceForTask(
                updatedTask.id,
                previous.map { it.copy(isActive = false) }
            )
            previous.filter { it.isActive }.forEach { scheduler.cancel(it.id) }
            return true
        }

        val scheduleChanged = previousTask.plannedDate != updatedTask.plannedDate ||
            previousTask.scheduledTime != updatedTask.scheduledTime
        if (!scheduleChanged) return true

        val zone = ZoneId.systemDefault()
        val rescheduled = previous.map { reminder ->
            if (!reminder.isActive) {
                reminder
            } else {
                val type = TaskReminderType.valueOf(reminder.type)
                val newTime = if (type == TaskReminderType.CUSTOM) {
                    reminder.scheduledAtEpochMillis
                } else {
                    try {
                        TaskReminderTime.resolve(
                            type = type,
                            plannedDate = updatedTask.plannedDate,
                            scheduledTime = updatedTask.scheduledTime,
                            zoneId = zone
                        )
                    } catch (exception: IllegalArgumentException) {
                        Log.w(TAG, "Deactivating reminder ${reminder.id}: ${exception.message}")
                        null
                    }
                }
                if (newTime == null || newTime <= nowEpochMillis) {
                    reminder.copy(isActive = false)
                } else {
                    reminder.copy(scheduledAtEpochMillis = newTime)
                }
            }
        }
        repository.replaceForTask(updatedTask.id, rescheduled)
        previous.filter { it.isActive }.forEach { scheduler.cancel(it.id) }
        if (!taskRemindersEnabled()) return true

        var exactAlarmAccessMissing = false
        rescheduled.filter { it.isActive }.forEach { reminder ->
            val result = scheduler.schedule(reminder, nowEpochMillis)
            if (result != ReminderScheduleResult.SCHEDULED) {
                Log.e(TAG, "Could not reschedule reminder ${reminder.id}: $result")
                if (result == ReminderScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED) {
                    exactAlarmAccessMissing = true
                }
            }
        }
        return !exactAlarmAccessMissing
    }

    suspend fun cancelForTask(taskId: String) {
        repository.getForTask(taskId).forEach { scheduler.cancel(it.id) }
    }

    suspend fun cancelReminder(reminderId: String) {
        scheduler.cancel(reminderId)
        repository.delete(reminderId)
    }

    suspend fun restorePending(
        taskLookup: suspend (String) -> TaskItem?,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (!taskRemindersEnabled()) {
            cancelPendingAlarms()
            return true
        }
        var exactAlarmAccessMissing = false
        repository.getActive().forEach { reminder ->
            val task = taskLookup(reminder.taskId)
            if (task == null || task.status == TaskStatus.COMPLETED) {
                repository.setActive(reminder.id, false)
                scheduler.cancel(reminder.id)
                return@forEach
            }

            val scheduledAt = if (reminder.type == TaskReminderType.CUSTOM.name) {
                reminder.scheduledAtEpochMillis
            } else {
                try {
                    TaskReminderTime.resolve(
                        type = TaskReminderType.valueOf(reminder.type),
                        plannedDate = task.plannedDate,
                        scheduledTime = task.scheduledTime,
                        zoneId = zoneId
                    )
                } catch (exception: IllegalArgumentException) {
                    Log.w(TAG, "Deactivating reminder ${reminder.id}: ${exception.message}")
                    null
                }
            }

            if (scheduledAt == null || scheduledAt <= nowEpochMillis) {
                repository.setActive(reminder.id, false)
                scheduler.cancel(reminder.id)
            } else {
                val restored = reminder.copy(scheduledAtEpochMillis = scheduledAt)
                repository.update(restored)
                val result = scheduler.schedule(restored, nowEpochMillis)
                if (result != ReminderScheduleResult.SCHEDULED) {
                    Log.w(TAG, "Could not restore reminder ${reminder.id}: $result")
                    if (result == ReminderScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED) {
                        exactAlarmAccessMissing = true
                    }
                }
            }
        }
        return !exactAlarmAccessMissing
    }

    suspend fun cancelPendingAlarms() {
        repository.getActive().forEach { reminder -> scheduler.cancel(reminder.id) }
    }

    companion object {
        private const val TAG = "DayloopReminder"
    }

    private fun toEntities(
        task: TaskItem,
        drafts: List<TaskReminderDraft>,
        nowEpochMillis: Long
    ): List<TaskReminderEntity> {
        require(task.status != TaskStatus.COMPLETED || drafts.isEmpty()) {
            "Completed tasks cannot have active reminders."
        }
        require(drafts.map { it.id }.distinct().size == drafts.size) {
            "Reminder IDs must be unique."
        }
        return drafts.map { draft ->
            val reminderAt = TaskReminderTime.resolve(
                type = draft.type,
                plannedDate = task.plannedDate,
                scheduledTime = task.scheduledTime,
                customAtEpochMillis = draft.customAtEpochMillis
            )
            TaskReminderTime.validateFuture(reminderAt, nowEpochMillis)
            TaskReminderInput(
                id = draft.id,
                type = draft.type,
                scheduledAtEpochMillis = reminderAt,
                createdAtEpochMillis = draft.createdAtEpochMillis
            ).toEntity(task.id)
        }
    }
}
