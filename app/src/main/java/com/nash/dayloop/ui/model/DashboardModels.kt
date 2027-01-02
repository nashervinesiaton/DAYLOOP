package com.nash.dayloop.ui.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.Instant
import java.time.LocalTime
import java.util.UUID

enum class TaskPriority(val label: String, val rank: Int) {
    LOW(label = "Low", rank = 1),
    MEDIUM(label = "Medium", rank = 2),
    HIGH(label = "High", rank = 3),
    URGENT(label = "Urgent", rank = 4)
}

enum class TaskStatus(val label: String) {
    TODO("To Do"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed")
}

enum class DeadlineAlertPreference(val label: String) {
    NONE("No alerts"),
    ONE_DAY_BEFORE("One day before"),
    ON_DEADLINE_DATE("On deadline date"),
    BOTH("Both")
}

enum class TaskFlexibility(val label: String) {
    FIXED("Fixed"),
    FLEXIBLE("Flexible"),
    UNSCHEDULED("Unscheduled")
}

enum class FlowEnergy(val label: String) {
    LOW(label = "Low"),
    MEDIUM(label = "Medium"),
    HIGH(label = "High")
}

enum class TaskStatusFilter(val label: String) {
    ALL("All"),
    TODO("To Do"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed")
}

enum class TaskSortOption(val label: String) {
    PRIORITY("Priority"),
    DEADLINE("Deadline"),
    PLANNED_DATE("Planned date"),
    DURATION("Duration"),
    TITLE("Title")
}

enum class NavDestination(val label: String) {
    HOME("Home"),
    TASKS("Tasks"),
    PLANNER("Planner"),
    INSIGHTS("Reflection"),
    SETTINGS("Settings")
}

@Immutable
data class SubtaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val isCompleted: Boolean = false
)

@Immutable
data class TaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val category: String = "General",
    val durationMinutes: Int = 30,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val status: TaskStatus = TaskStatus.TODO,
    val plannedDate: LocalDate? = null,
    val scheduledTime: LocalTime? = null,
    val deadline: LocalDate? = null,
    val deadlineAlertPreference: DeadlineAlertPreference = DeadlineAlertPreference.NONE,
    val energy: FlowEnergy = FlowEnergy.MEDIUM,
    val flexibility: TaskFlexibility = TaskFlexibility.FLEXIBLE,
    val subtasks: List<SubtaskItem> = emptyList(),
    val completedAt: Instant? = null,
    val actualDurationMinutes: Int? = null
) {
    val isCompleted: Boolean get() = status == TaskStatus.COMPLETED
    val completedSubtaskCount: Int get() = subtasks.count { it.isCompleted }
}

val DefaultTaskCategories = listOf(
    "Work",
    "Learning",
    "Planning",
    "Personal",
    "Health"
)

@Immutable
data class DashboardUiState(
    val tasks: List<TaskItem> = sampleDashboardTasks(),
    val selectedDestination: NavDestination = NavDestination.HOME,
    val showCompletedTasks: Boolean = false,
    val isFlowSheetOpen: Boolean = false,
    val selectedFlowMinutes: Int = 30,
    val selectedFlowEnergy: FlowEnergy = FlowEnergy.MEDIUM
) {
    val totalCount: Int get() = tasks.size
    val completedCount: Int get() = tasks.count { it.isCompleted }
    val incompleteTasks: List<TaskItem> get() = tasks.filterNot { it.isCompleted }
    val completedTasks: List<TaskItem> get() = tasks.filter { it.isCompleted }
    val remainingCount: Int get() = incompleteTasks.size
    val remainingMinutes: Int get() = incompleteTasks.sumOf { it.durationMinutes }

    fun recommendedTask(): TaskItem? {
        val pending = incompleteTasks
        if (pending.isEmpty()) return null

        val fitsTime = pending.filter { it.durationMinutes <= selectedFlowMinutes }
        val pool = fitsTime.ifEmpty { pending }

        return when (selectedFlowEnergy) {
            FlowEnergy.LOW -> pool.sortedWith(
                compareBy<TaskItem> { it.durationMinutes }
                    .thenByDescending { it.priority.rank }
            ).first()
            FlowEnergy.MEDIUM -> pool.sortedWith(
                compareByDescending<TaskItem> { it.priority.rank >= TaskPriority.HIGH.rank && it.durationMinutes <= selectedFlowMinutes }
                    .thenByDescending { it.priority.rank }
                    .thenBy { it.durationMinutes }
            ).first()
            FlowEnergy.HIGH -> pool.sortedWith(
                compareByDescending<TaskItem> { it.priority.rank }
                    .thenByDescending { it.durationMinutes }
            ).first()
        }
    }
}

internal fun dailyProgressMilestoneAfterCompletion(
    completedCountBefore: Int,
    totalCount: Int
): Int? {
    if (totalCount <= 0) return null

    val completedBefore = completedCountBefore.coerceIn(0, totalCount)
    if (completedBefore == totalCount) return null
    val completedAfter = completedBefore + 1

    return intArrayOf(25, 50, 75, 100).lastOrNull { milestone ->
        completedBefore.toLong() * 100 < milestone.toLong() * totalCount &&
            completedAfter.toLong() * 100 >= milestone.toLong() * totalCount
    }
}

fun sampleDashboardTasks(today: LocalDate = LocalDate.now()): List<TaskItem> = listOf(
    TaskItem(
        id = "task-1",
        title = "Review project documentation",
        description = "Check architecture notes and confirm API contract before the team sync.",
        category = "Work",
        durationMinutes = 30,
        priority = TaskPriority.HIGH,
        status = TaskStatus.IN_PROGRESS,
        plannedDate = today,
        deadline = today.plusDays(2),
        energy = FlowEnergy.MEDIUM,
        flexibility = TaskFlexibility.FIXED,
        subtasks = listOf(
            SubtaskItem(id = "sub-1", title = "Read updated onboarding section", isCompleted = true),
            SubtaskItem(id = "sub-2", title = "Leave comments on open questions", isCompleted = false)
        )
    ),
    TaskItem(
        id = "task-2",
        title = "Study Kotlin fundamentals",
        description = "Practice coroutines, Flow basics, and immutable state patterns.",
        category = "Learning",
        durationMinutes = 45,
        priority = TaskPriority.MEDIUM,
        status = TaskStatus.TODO,
        plannedDate = today,
        deadline = null,
        energy = FlowEnergy.HIGH,
        flexibility = TaskFlexibility.FLEXIBLE,
        subtasks = listOf(
            SubtaskItem(id = "sub-3", title = "Finish structured concurrency chapter", isCompleted = false),
            SubtaskItem(id = "sub-4", title = "Write two practice snippets", isCompleted = false)
        )
    ),
    TaskItem(
        id = "task-3",
        title = "Organize weekly schedule",
        description = "Block deep-work sessions and align upcoming deadlines.",
        category = "Planning",
        durationMinutes = 15,
        priority = TaskPriority.LOW,
        status = TaskStatus.TODO,
        plannedDate = today.plusDays(1),
        deadline = today.plusDays(3),
        energy = FlowEnergy.LOW,
        flexibility = TaskFlexibility.FLEXIBLE
    ),
    TaskItem(
        id = "task-4",
        title = "Daily standup notes",
        description = "Summarize yesterday's progress and today's focus items.",
        category = "Work",
        durationMinutes = 10,
        priority = TaskPriority.MEDIUM,
        status = TaskStatus.COMPLETED,
        plannedDate = today,
        deadline = today,
        energy = FlowEnergy.LOW,
        flexibility = TaskFlexibility.FIXED
    ),
    TaskItem(
        id = "task-5",
        title = "Morning inbox triage",
        description = "Archive resolved threads and flag action items.",
        category = "Personal",
        durationMinutes = 15,
        priority = TaskPriority.LOW,
        status = TaskStatus.COMPLETED,
        plannedDate = today,
        deadline = null,
        energy = FlowEnergy.LOW,
        flexibility = TaskFlexibility.UNSCHEDULED
    )
)
