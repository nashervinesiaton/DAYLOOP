package com.nash.dayloop.ui.flow

import androidx.compose.runtime.Immutable
import com.nash.dayloop.data.settings.DateDisplayFormat
import com.nash.dayloop.ui.model.FlowEnergy
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskPriority
import com.nash.dayloop.ui.tasks.formatRelativeDate
import com.nash.dayloop.ui.tasks.isDeadlineOverdue
import java.time.LocalDate

@Immutable
data class FlowRecommendationResult(
    val task: TaskItem,
    val score: Double,
    val explanation: String,
    val isExactMatch: Boolean = true
)

/**
 * Deterministic, rule-based Flow Engine recommendation system.
 * Evaluates unfinished tasks using 5 weighted criteria:
 * - Deadline Urgency (30%)
 * - Task Priority (25%)
 * - Available Time Compatibility (20%)
 * - Energy Compatibility (15%)
 * - Planned Date Relevance (10%)
 */
object FlowEngine {

    fun recommendTasks(
        tasks: List<TaskItem>,
        availableMinutes: Int,
        currentEnergy: FlowEnergy,
        currentDate: LocalDate = LocalDate.now(),
        dateFormat: DateDisplayFormat = DateDisplayFormat.DAY_MONTH_YEAR
    ): List<FlowRecommendationResult> {
        val pendingTasks = tasks.filterNot { it.isCompleted }
        if (pendingTasks.isEmpty()) return emptyList()

        val scored = pendingTasks.map { task ->
            val scoreResult = calculateScore(
                task,
                availableMinutes,
                currentEnergy,
                currentDate,
                dateFormat
            )
            scoreResult
        }

        return scored.sortedByDescending { it.score }
    }

    private fun calculateScore(
        task: TaskItem,
        availableMinutes: Int,
        currentEnergy: FlowEnergy,
        currentDate: LocalDate,
        dateFormat: DateDisplayFormat
    ): FlowRecommendationResult {
        // 1. Deadline Urgency (30%)
        val deadlineScore = when {
            task.deadline == null -> 0.20
            isDeadlineOverdue(task.deadline, task.isCompleted, currentDate) -> 1.00
            task.deadline == currentDate -> 0.95
            task.deadline == currentDate.plusDays(1) -> 0.80
            task.deadline.isBefore(currentDate.plusDays(3)) -> 0.60
            task.deadline.isBefore(currentDate.plusDays(7)) -> 0.40
            else -> 0.25
        }

        // 2. Task Priority (25%)
        val priorityScore = when (task.priority) {
            TaskPriority.URGENT -> 1.00
            TaskPriority.HIGH -> 0.75
            TaskPriority.MEDIUM -> 0.50
            TaskPriority.LOW -> 0.25
        }

        // 3. Available Time Compatibility (20%)
        val duration = task.durationMinutes.coerceAtLeast(1)
        val timeScore = when {
            duration <= availableMinutes && duration >= (availableMinutes * 0.6).toInt() -> 1.00
            duration <= availableMinutes -> 0.85
            duration <= availableMinutes + 10 -> 0.55
            duration <= availableMinutes + 20 -> 0.35
            else -> 0.15
        }

        // 4. Energy Compatibility (15%)
        val energyScore = when {
            task.energy == currentEnergy -> 1.00
            task.energy == FlowEnergy.LOW && currentEnergy == FlowEnergy.HIGH -> 0.75
            task.energy == FlowEnergy.MEDIUM && currentEnergy == FlowEnergy.HIGH -> 0.85
            task.energy == FlowEnergy.HIGH && currentEnergy == FlowEnergy.LOW -> 0.30
            else -> 0.50
        }

        // 5. Planned Date Relevance (10%)
        val plannedScore = when {
            task.plannedDate == currentDate -> 1.00
            task.plannedDate != null && task.plannedDate.isBefore(currentDate) -> 0.85
            task.plannedDate != null && task.plannedDate.isAfter(currentDate) -> 0.30
            else -> 0.50
        }

        val totalScore = (deadlineScore * 0.30) +
            (priorityScore * 0.25) +
            (timeScore * 0.20) +
            (energyScore * 0.15) +
            (plannedScore * 0.10)

        val isExactMatch = duration <= availableMinutes
        val explanation = generateExplanation(
            task = task,
            deadlineScore = deadlineScore,
            priorityScore = priorityScore,
            timeScore = timeScore,
            energyScore = energyScore,
            plannedScore = plannedScore,
            availableMinutes = availableMinutes,
            currentEnergy = currentEnergy,
            currentDate = currentDate,
            dateFormat = dateFormat
        )

        return FlowRecommendationResult(
            task = task,
            score = totalScore,
            explanation = explanation,
            isExactMatch = isExactMatch
        )
    }

    private fun generateExplanation(
        task: TaskItem,
        deadlineScore: Double,
        priorityScore: Double,
        timeScore: Double,
        energyScore: Double,
        plannedScore: Double,
        availableMinutes: Int,
        currentEnergy: FlowEnergy,
        currentDate: LocalDate,
        dateFormat: DateDisplayFormat
    ): String {
        return when {
            deadlineScore >= 0.90 && task.deadline != null -> {
                val dueLabel = if (task.deadline == currentDate) {
                    "due today"
                } else {
                    "overdue (${formatRelativeDate(task.deadline, currentDate, dateFormat)})"
                }
                "Task is $dueLabel and matches your $availableMinutes-minute focus block."
            }
            priorityScore >= 0.75 && timeScore >= 0.80 -> {
                "${task.priority.label}-priority task that fits perfectly into your $availableMinutes-minute window."
            }
            energyScore >= 0.85 && priorityScore >= 0.50 -> {
                "Matches your ${currentEnergy.label} energy level and allows key progress on a ${task.priority.label.lowercase()} priority item."
            }
            plannedScore >= 0.85 && timeScore >= 0.80 -> {
                "Planned for today and ideal for your $availableMinutes-minute available window."
            }
            timeScore < 0.60 -> {
                "Slightly longer than $availableMinutes min, but a top priority task to start making progress on."
            }
            else -> {
                "Best overall match based on your available time, priority, and schedule."
            }
        }
    }
}
