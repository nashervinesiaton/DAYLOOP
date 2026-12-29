package com.nash.dayloop.data.local

import androidx.room3.ColumnTypeConverter
import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject
import com.nash.dayloop.ui.model.FlowEnergy
import com.nash.dayloop.ui.model.DeadlineAlertPreference
import com.nash.dayloop.ui.model.SubtaskItem
import com.nash.dayloop.ui.model.TaskFlexibility
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskPriority
import com.nash.dayloop.ui.model.TaskStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["status"]),
        Index(value = ["plannedDateEpochDay"]),
        Index(value = ["deadlineEpochDay"])
    ]
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    val durationMinutes: Int,
    val priority: String,
    val status: String,
    val plannedDateEpochDay: Long?,
    val scheduledTimeMinutes: Int?,
    val deadlineEpochDay: Long?,
    @ColumnInfo(defaultValue = "'NONE'") val deadlineAlertPreference: String,
    val energy: String,
    val flexibility: String,
    val subtasksJson: String,
    val completedAtEpochMillis: Long?,
    val actualDurationMinutes: Int?
)

@Entity(
    tableName = "task_activities",
    indices = [
        Index(value = ["taskId", "occurredAtEpochMillis"]),
        Index(value = ["type", "occurredAtEpochMillis"])
    ]
)
data class TaskActivityEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val taskTitle: String,
    val type: String,
    val occurredAtEpochMillis: Long,
    val fromStatus: String?,
    val toStatus: String?,
    val previousPlannedDateEpochDay: Long?,
    val plannedDateEpochDay: Long?,
    val estimatedDurationMinutes: Int,
    val actualDurationMinutes: Int?
)

@Entity(tableName = "database_metadata")
data class DatabaseMetadataEntity(
    @PrimaryKey val id: Int = 1,
    val sampleTasksSeeded: Boolean = true
)

class TaskConverters {
    @ColumnTypeConverter
    fun subtasksToJson(subtasks: List<SubtaskItem>): String =
        JSONArray().apply {
            subtasks.forEach { subtask ->
                put(
                    JSONObject()
                        .put("id", subtask.id)
                        .put("title", subtask.title)
                        .put("isCompleted", subtask.isCompleted)
                )
            }
        }.toString()

    @ColumnTypeConverter
    fun jsonToSubtasks(value: String): List<SubtaskItem> {
        val json = JSONArray(value)
        return List(json.length()) { index ->
            val subtask = json.getJSONObject(index)
            SubtaskItem(
                id = subtask.getString("id"),
                title = subtask.getString("title"),
                isCompleted = subtask.getBoolean("isCompleted")
            )
        }
    }
}

internal fun TaskItem.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title,
    description = description,
    category = category,
    durationMinutes = durationMinutes,
    priority = priority.name,
    status = status.name,
    plannedDateEpochDay = plannedDate?.toEpochDay(),
    scheduledTimeMinutes = scheduledTime?.let { it.hour * 60 + it.minute },
    deadlineEpochDay = deadline?.toEpochDay(),
    deadlineAlertPreference = deadlineAlertPreference.name,
    energy = energy.name,
    flexibility = flexibility.name,
    subtasksJson = TaskConverters().subtasksToJson(subtasks),
    completedAtEpochMillis = completedAt?.toEpochMilli(),
    actualDurationMinutes = actualDurationMinutes
)

internal fun TaskEntity.toTaskItem(): TaskItem = TaskItem(
    id = id,
    title = title,
    description = description,
    category = category,
    durationMinutes = durationMinutes,
    priority = TaskPriority.valueOf(priority),
    status = TaskStatus.valueOf(status),
    plannedDate = plannedDateEpochDay?.let(LocalDate::ofEpochDay),
    scheduledTime = scheduledTimeMinutes?.let { LocalTime.of(it / 60, it % 60) },
    deadline = deadlineEpochDay?.let(LocalDate::ofEpochDay),
    deadlineAlertPreference = DeadlineAlertPreference.valueOf(deadlineAlertPreference),
    energy = FlowEnergy.valueOf(energy),
    flexibility = TaskFlexibility.valueOf(flexibility),
    subtasks = TaskConverters().jsonToSubtasks(subtasksJson),
    completedAt = completedAtEpochMillis?.let(Instant::ofEpochMilli),
    actualDurationMinutes = actualDurationMinutes
)
