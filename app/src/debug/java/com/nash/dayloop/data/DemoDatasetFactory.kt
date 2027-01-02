package com.nash.dayloop.data

import com.nash.dayloop.data.local.TaskActivityEntity
import com.nash.dayloop.data.local.TaskReminderEntity
import com.nash.dayloop.ui.model.DeadlineAlertPreference
import com.nash.dayloop.ui.model.FlowEnergy
import com.nash.dayloop.ui.model.SubtaskItem
import com.nash.dayloop.ui.model.TaskFlexibility
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskPriority
import com.nash.dayloop.ui.model.TaskStatus
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.Instant

data class DemoDataset(
    val tasks: List<TaskItem>,
    val activities: List<TaskActivityEntity>,
    val reminders: List<TaskReminderEntity>
)

object DemoDatasetFactory {
    private const val ID_PREFIX = "dayloop-demo-v1"
    private const val FIRST_DAY_OFFSET = -29L
    private const val LAST_DAY_OFFSET = 3L
    private const val SLOT_COUNT = 2
    private val postponedOffsets = setOf(-4L, -12L, -20L)
    private val overdueOffsets = setOf(-2L, -6L, -11L, -18L, -25L)

    private data class TaskTemplate(
        val title: String,
        val description: String,
        val category: String,
        val priority: TaskPriority,
        val durationMinutes: Int,
        val energy: FlowEnergy
    )

    private val templates = listOf(
        TaskTemplate(
            "Review the project brief",
            "Confirm the goals, open questions, and next steps before the team check-in.",
            "Work",
            TaskPriority.HIGH,
            45,
            FlowEnergy.MEDIUM
        ),
        TaskTemplate(
            "Reply to important messages",
            "Clear the messages that need a considered response and flag anything to follow up.",
            "Work",
            TaskPriority.MEDIUM,
            25,
            FlowEnergy.LOW
        ),
        TaskTemplate(
            "Prepare the weekly update",
            "Summarize progress, decisions, and the work that needs attention next.",
            "Work",
            TaskPriority.URGENT,
            60,
            FlowEnergy.HIGH
        ),
        TaskTemplate(
            "Practice Kotlin and coroutines",
            "Work through a small example using structured concurrency and Flow.",
            "Learning",
            TaskPriority.MEDIUM,
            40,
            FlowEnergy.HIGH
        ),
        TaskTemplate(
            "Read a chapter and take notes",
            "Capture the useful ideas and one thing to try in the next study session.",
            "Learning",
            TaskPriority.LOW,
            35,
            FlowEnergy.LOW
        ),
        TaskTemplate(
            "Plan the week ahead",
            "Choose a few priorities and leave breathing room around fixed commitments.",
            "Planning",
            TaskPriority.HIGH,
            30,
            FlowEnergy.MEDIUM
        ),
        TaskTemplate(
            "Tidy the workspace",
            "Reset the desk and put away the things that make it harder to focus.",
            "Personal",
            TaskPriority.LOW,
            20,
            FlowEnergy.LOW
        ),
        TaskTemplate(
            "Book the next appointment",
            "Check availability and add the confirmed time to the calendar.",
            "Personal",
            TaskPriority.MEDIUM,
            15,
            FlowEnergy.LOW
        ),
        TaskTemplate(
            "Take a walk outside",
            "Step away from the screen for a short walk and a change of pace.",
            "Health",
            TaskPriority.MEDIUM,
            30,
            FlowEnergy.MEDIUM
        ),
        TaskTemplate(
            "Stretch and reset",
            "Take a few minutes to stretch between longer blocks of focused work.",
            "Health",
            TaskPriority.LOW,
            15,
            FlowEnergy.LOW
        )
    )

    fun create(
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
        now: Instant = today.atTime(LocalTime.MAX).atZone(zoneId).toInstant()
    ): DemoDataset {
        val tasks = mutableListOf<TaskItem>()
        val activities = mutableListOf<TaskActivityEntity>()

        for (dayIndex in 0..(LAST_DAY_OFFSET - FIRST_DAY_OFFSET).toInt()) {
            val offset = FIRST_DAY_OFFSET + dayIndex
            val date = today.plusDays(offset)
            val slotsForDay = if (dayIndex % 3 == 0 && offset !in postponedOffsets) {
                1
            } else {
                SLOT_COUNT
            }

            repeat(slotsForDay) { slot ->
                val template = templates[(dayIndex * 2 + slot) % templates.size]
                val taskId = taskId(dayIndex, slot)
                val isPostponed = offset in postponedOffsets && slot == 0
                val plannedDate = date.plusDays(if (isPostponed) 1 else 0)
                val scheduledTime = if ((dayIndex + slot) % 11 == 0 && offset <= 0) {
                    null
                } else {
                    LocalTime.of(9, 0).plusMinutes((dayIndex * 37L + slot * 83L) % 360)
                }
                val status = taskStatus(offset, dayIndex, slot, isPostponed)
                val actualDuration = if (status == TaskStatus.COMPLETED) {
                    listOf(18, 27, 35, 42, 50, 63, 75)[(dayIndex + slot) % 7]
                } else {
                    null
                }
                val completionTime = if (actualDuration != null) {
                    LocalTime.of(11 + (dayIndex + slot) % 6, (dayIndex * 11 + slot * 17) % 60)
                } else {
                    null
                }
                val completedAt = completionTime?.let {
                    activityTimestamp(plannedDate, it, today, now, zoneId)
                }
                val hasStatusHistory = status == TaskStatus.COMPLETED &&
                    (dayIndex + slot) % 4 == 0
                val deadline = when {
                    offset in overdueOffsets && slot == 0 -> plannedDate.minusDays(1)
                    else -> plannedDate.plusDays(if (template.priority == TaskPriority.URGENT) 1 else 2)
                }
                val subtasks = if ((dayIndex + slot) % 4 == 0) {
                    listOf(
                        SubtaskItem(
                            id = "$taskId-subtask-1",
                            title = "Gather the key details",
                            isCompleted = status == TaskStatus.COMPLETED
                        ),
                        SubtaskItem(
                            id = "$taskId-subtask-2",
                            title = "Choose the next action",
                            isCompleted = status == TaskStatus.COMPLETED
                        )
                    )
                } else {
                    emptyList()
                }
                val task = TaskItem(
                    id = taskId,
                    title = template.title,
                    description = template.description,
                    category = template.category,
                    durationMinutes = template.durationMinutes,
                    priority = template.priority,
                    status = status,
                    plannedDate = plannedDate,
                    scheduledTime = scheduledTime,
                    deadline = deadline,
                    deadlineAlertPreference = DeadlineAlertPreference.NONE,
                    energy = template.energy,
                    flexibility = when {
                        scheduledTime == null -> TaskFlexibility.UNSCHEDULED
                        (dayIndex + slot) % 4 == 0 -> TaskFlexibility.FIXED
                        else -> TaskFlexibility.FLEXIBLE
                    },
                    subtasks = subtasks,
                    completedAt = completedAt?.let(java.time.Instant::ofEpochMilli),
                    actualDurationMinutes = actualDuration
                )
                tasks += task

                if (isPostponed) {
                    activities += TaskActivityEntity(
                        id = activityId(dayIndex, slot, "postponed"),
                        taskId = taskId,
                        taskTitle = task.title,
                        type = POSTPONED,
                        occurredAtEpochMillis = toEpochMillis(
                            date,
                            scheduledTime ?: LocalTime.of(14, 0),
                            zoneId
                        ),
                        fromStatus = null,
                        toStatus = null,
                        previousPlannedDateEpochDay = date.toEpochDay(),
                        plannedDateEpochDay = plannedDate.toEpochDay(),
                        estimatedDurationMinutes = task.durationMinutes,
                        actualDurationMinutes = null
                    )
                }

                if (status == TaskStatus.IN_PROGRESS || hasStatusHistory) {
                    activities += TaskActivityEntity(
                        id = activityId(dayIndex, slot, "status-changed"),
                        taskId = taskId,
                        taskTitle = task.title,
                        type = STATUS_CHANGED,
                        occurredAtEpochMillis = activityTimestamp(
                            plannedDate,
                            LocalTime.of(9, 15),
                            today,
                            now,
                            zoneId
                        ),
                        fromStatus = TaskStatus.TODO.name,
                        toStatus = TaskStatus.IN_PROGRESS.name,
                        previousPlannedDateEpochDay = null,
                        plannedDateEpochDay = null,
                        estimatedDurationMinutes = task.durationMinutes,
                        actualDurationMinutes = null
                    )
                }

                if (status == TaskStatus.COMPLETED) {
                    activities += TaskActivityEntity(
                        id = activityId(dayIndex, slot, "completed"),
                        taskId = taskId,
                        taskTitle = task.title,
                        type = COMPLETED,
                        occurredAtEpochMillis = requireNotNull(completedAt),
                        fromStatus = if (hasStatusHistory) {
                            TaskStatus.IN_PROGRESS.name
                        } else {
                            TaskStatus.TODO.name
                        },
                        toStatus = TaskStatus.COMPLETED.name,
                        previousPlannedDateEpochDay = null,
                        plannedDateEpochDay = null,
                        estimatedDurationMinutes = task.durationMinutes,
                        actualDurationMinutes = actualDuration
                    )
                }
            }
        }

        val reminders = (30..32).map { dayIndex ->
            val task = tasks.single { it.id == taskId(dayIndex, 0) }
            val plannedDate = requireNotNull(task.plannedDate)
            val scheduledTime = requireNotNull(task.scheduledTime)
            val reminderAt = plannedDate.atTime(scheduledTime)
                .minusMinutes(15)
                .atZone(zoneId)
                .toInstant()
                .toEpochMilli()
            TaskReminderEntity(
                id = reminderId(dayIndex, 0),
                taskId = task.id,
                scheduledAtEpochMillis = reminderAt,
                type = "FIFTEEN_MINUTES_BEFORE",
                isActive = true,
                createdAtEpochMillis = toEpochMillis(today, LocalTime.of(8, 0), zoneId)
            )
        }

        return DemoDataset(tasks, activities, reminders)
    }

    fun allTaskIds(): List<String> =
        (0..(LAST_DAY_OFFSET - FIRST_DAY_OFFSET).toInt()).flatMap { dayIndex ->
            (0 until SLOT_COUNT).map { slot -> taskId(dayIndex, slot) }
        }

    fun allActivityIds(): List<String> = allTaskIds().flatMap { id ->
        listOf(
            "$id-activity-$COMPLETED_ID",
            "$id-activity-$STATUS_CHANGED_ID",
            "$id-activity-$POSTPONED_ID"
        )
    }

    fun allReminderIds(): List<String> = (30..32).map { dayIndex ->
        reminderId(dayIndex, 0)
    }

    private fun taskStatus(
        dayOffset: Long,
        dayIndex: Int,
        slot: Int,
        isPostponed: Boolean
    ): TaskStatus = when {
        dayOffset > 0 -> TaskStatus.TODO
        dayOffset == 0L && slot == 0 -> TaskStatus.COMPLETED
        dayOffset == 0L || dayOffset == -1L && slot == 1 -> TaskStatus.IN_PROGRESS
        isPostponed -> TaskStatus.TODO
        dayOffset in overdueOffsets && slot == 0 -> TaskStatus.TODO
        dayOffset >= -6L -> TaskStatus.COMPLETED
        (dayIndex + slot) % 5 == 0 -> TaskStatus.TODO
        else -> TaskStatus.COMPLETED
    }

    private fun taskId(dayIndex: Int, slot: Int) = "$ID_PREFIX-task-$dayIndex-$slot"

    private fun activityId(dayIndex: Int, slot: Int, type: String) =
        "${taskId(dayIndex, slot)}-activity-$type"

    private fun reminderId(dayIndex: Int, slot: Int) =
        "$ID_PREFIX-reminder-$dayIndex-$slot"

    private fun toEpochMillis(date: LocalDate, time: LocalTime, zoneId: ZoneId): Long =
        date.atTime(time).atZone(zoneId).toInstant().toEpochMilli()

    private fun activityTimestamp(
        date: LocalDate,
        time: LocalTime,
        today: LocalDate,
        now: Instant,
        zoneId: ZoneId
    ): Long {
        val timestamp = date.atTime(time).atZone(zoneId).toInstant()
        if (date != today || !timestamp.isAfter(now)) return timestamp.toEpochMilli()
        return now.minusSeconds(60)
            .coerceAtLeast(today.atStartOfDay(zoneId).toInstant())
            .toEpochMilli()
    }

    private const val COMPLETED = "COMPLETED"
    private const val STATUS_CHANGED = "STATUS_CHANGED"
    private const val POSTPONED = "POSTPONED"
    private const val COMPLETED_ID = "completed"
    private const val STATUS_CHANGED_ID = "status-changed"
    private const val POSTPONED_ID = "postponed"
}
