package com.nash.dayloop.data.reminders

import com.nash.dayloop.data.local.TaskReminderEntity
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

enum class TaskReminderType(val label: String, val offsetMinutes: Long?) {
    AT_SCHEDULED_TIME("At scheduled time", 0),
    FIVE_MINUTES_BEFORE("5 minutes before", 5),
    FIFTEEN_MINUTES_BEFORE("15 minutes before", 15),
    THIRTY_MINUTES_BEFORE("30 minutes before", 30),
    ONE_HOUR_BEFORE("1 hour before", 60),
    CUSTOM("Custom date and time", null)
}

data class TaskReminderDraft(
    val id: String = UUID.randomUUID().toString(),
    val type: TaskReminderType,
    val customAtEpochMillis: Long? = null,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

data class TaskReminderInput(
    val id: String,
    val type: TaskReminderType,
    val scheduledAtEpochMillis: Long,
    val isActive: Boolean = true,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
) {
    fun toEntity(taskId: String) = TaskReminderEntity(
        id = id,
        taskId = taskId,
        scheduledAtEpochMillis = scheduledAtEpochMillis,
        type = type.name,
        isActive = isActive,
        createdAtEpochMillis = createdAtEpochMillis
    )
}

object TaskReminderTime {
    fun resolve(
        type: TaskReminderType,
        plannedDate: LocalDate?,
        scheduledTime: LocalTime?,
        customAtEpochMillis: Long? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        if (type == TaskReminderType.CUSTOM) {
            return requireNotNull(customAtEpochMillis) {
                "Choose a date and time for this custom reminder."
            }
        }
        val date = requireNotNull(plannedDate) {
            "Set a planned date and time before using a schedule-based reminder."
        }
        val time = requireNotNull(scheduledTime) {
            "Set a planned date and time before using a schedule-based reminder."
        }
        val scheduledAt = date.atTime(time).atZone(zoneId).toInstant()
        return scheduledAt.minusSeconds(requireNotNull(type.offsetMinutes) * 60).toEpochMilli()
    }

    fun validateFuture(reminderAtEpochMillis: Long, nowEpochMillis: Long = System.currentTimeMillis()) {
        require(reminderAtEpochMillis > nowEpochMillis) {
            "Reminder time must be in the future."
        }
    }
}

fun TaskReminderEntity.toInput(): TaskReminderInput = TaskReminderInput(
    id = id,
    type = TaskReminderType.valueOf(type),
    scheduledAtEpochMillis = scheduledAtEpochMillis,
    isActive = isActive,
    createdAtEpochMillis = createdAtEpochMillis
)

fun TaskReminderInput.toDraft(): TaskReminderDraft = TaskReminderDraft(
    id = id,
    type = type,
    customAtEpochMillis = scheduledAtEpochMillis.takeIf { type == TaskReminderType.CUSTOM },
    createdAtEpochMillis = createdAtEpochMillis
)