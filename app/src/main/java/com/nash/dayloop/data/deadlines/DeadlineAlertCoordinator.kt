package com.nash.dayloop.data.deadlines

import android.util.Log
import com.nash.dayloop.data.DeadlineAlertRepository
import com.nash.dayloop.data.local.DeadlineAlertEntity
import com.nash.dayloop.data.reminders.DeadlineAlertAlarmScheduler
import com.nash.dayloop.data.reminders.ReminderScheduleResult
import com.nash.dayloop.ui.model.DeadlineAlertPreference
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskStatus
import java.time.ZoneId

class DeadlineAlertCoordinator(
    private val repository: DeadlineAlertRepository,
    private val scheduler: DeadlineAlertAlarmScheduler,
    private val settings: DeadlineAlertSettings
) {
    suspend fun saveForTask(
        task: TaskItem,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        val previous = repository.getForTask(task.id)
        previous.forEach { scheduler.cancelDeadlineAlert(it.id) }

        if (!settings.isEnabled()) {
            repository.replaceForTask(
                task.id,
                previous.map { it.copy(isActive = false) }
            )
            return true
        }

        val alertTypes = when (task.deadlineAlertPreference) {
            DeadlineAlertPreference.NONE -> emptyList()
            DeadlineAlertPreference.ONE_DAY_BEFORE -> listOf(DeadlineAlertType.DAY_BEFORE)
            DeadlineAlertPreference.ON_DEADLINE_DATE -> listOf(DeadlineAlertType.DEADLINE_DATE)
            DeadlineAlertPreference.BOTH -> DeadlineAlertType.entries
        }
        val oldById = previous.associateBy(DeadlineAlertEntity::id)
        val desired = if (task.status == TaskStatus.COMPLETED) {
            emptyList()
        } else {
            alertTypes.mapNotNull { type ->
                val scheduledAt = DeadlineAlertTime.calculate(task, type, zoneId) ?: return@mapNotNull null
                if (scheduledAt <= nowEpochMillis) return@mapNotNull null
                val alertId = alertId(task.id, type)
                val old = oldById[alertId]
                if (old?.isFired == true && old.scheduledAtEpochMillis == scheduledAt) {
                    old
                } else {
                    DeadlineAlertEntity(
                        id = alertId,
                        taskId = task.id,
                        scheduledAtEpochMillis = scheduledAt,
                        type = type.name,
                        isActive = true
                    )
                }
            }
        }

        repository.replaceForTask(task.id, desired)
        var exactAlarmAccessMissing = false
        desired.filter { it.isActive }.forEach { alert ->
            when (val result = scheduler.scheduleDeadlineAlert(alert, nowEpochMillis)) {
                ReminderScheduleResult.SCHEDULED,
                ReminderScheduleResult.TIME_NOT_IN_FUTURE -> Unit
                ReminderScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED -> {
                    exactAlarmAccessMissing = true
                    Log.w(TAG, "Exact-alarm access is required for deadline alert ${alert.id}.")
                }
            }
        }
        return !exactAlarmAccessMissing
    }

    suspend fun cancelForTask(taskId: String) {
        repository.getForTask(taskId).forEach { scheduler.cancelDeadlineAlert(it.id) }
        repository.deactivateForTask(taskId)
    }

    suspend fun setGloballyEnabled(enabled: Boolean, tasks: List<TaskItem>): Boolean {
        settings.setEnabled(enabled)
        return if (enabled) {
            tasks.map { task -> saveForTask(task) }.all { it }
        } else {
            repository.getPending().forEach { alert ->
                scheduler.cancelDeadlineAlert(alert.id)
                repository.deactivateForTask(alert.taskId)
            }
            true
        }
    }

    suspend fun restorePending(
        tasks: List<TaskItem>,
        nowEpochMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (!settings.isEnabled()) {
            repository.getPending().forEach { alert ->
                scheduler.cancelDeadlineAlert(alert.id)
                repository.deactivateForTask(alert.taskId)
            }
            return true
        }
        var exactAlarmAccessMissing = false
        tasks.forEach { task ->
            if (!saveForTask(task, nowEpochMillis, zoneId)) exactAlarmAccessMissing = true
        }
        return !exactAlarmAccessMissing
    }

    suspend fun markFired(alertId: String): DeadlineAlertEntity? {
        val alert = repository.getById(alertId) ?: return null
        if (!alert.isActive || alert.isFired) return null
        return alert.takeIf { repository.markFired(alertId) }
            ?.copy(isActive = false, isFired = true)
    }

    companion object {
        fun alertId(taskId: String, type: DeadlineAlertType): String =
            "$taskId:${type.name}"

        private const val TAG = "DayloopDeadlineAlert"
    }
}
