package com.nash.dayloop.data

import com.nash.dayloop.data.local.TaskActivityEntity
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskStatus
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

object ReflectionCalculator {
    fun calculate(
        weekStart: LocalDate,
        today: LocalDate,
        tasks: List<TaskItem>,
        activities: List<TaskActivityEntity>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        weekStartsOn: DayOfWeek = DayOfWeek.MONDAY
    ): ReflectionWeekSummary {
        require(weekStart.dayOfWeek == weekStartsOn) {
            "Reflection week start must match the selected first day of week."
        }

        val weekEnd = weekStart.plusDays(6)
        val datedActivities = activities.map { activity ->
            activity to Instant.ofEpochMilli(activity.occurredAtEpochMillis)
                .atZone(zoneId)
                .toLocalDate()
        }
        val thisWeekActivities = datedActivities.filter { (_, date) ->
            date >= weekStart && date <= weekEnd
        }
        val completionEvents = thisWeekActivities.filter { (activity, _) ->
            activity.type == COMPLETED
        }
        val firstCompletionByTask = completionEvents
            .groupBy { (activity, _) -> activity.taskId }
            .values
            .map { taskEvents -> taskEvents.minBy { (activity, _) -> activity.occurredAtEpochMillis } }
        val completedTaskIds = firstCompletionByTask
            .mapTo(mutableSetOf()) { (activity, _) -> activity.taskId }

        val currentTasks = tasks.associateBy { it.id }
        val currentTaskIds = currentTasks.keys
        val postponedEvents = thisWeekActivities.filter { (activity, _) ->
            activity.type == POSTPONED && activity.taskId in currentTaskIds
        }
        val postponedTaskIds = postponedEvents.mapTo(mutableSetOf()) { (activity, _) ->
            activity.taskId
        }
        val postponedFromThisWeekIds = postponedEvents.mapNotNullTo(mutableSetOf()) { (activity, _) ->
            val previousDate = activity.previousPlannedDateEpochDay?.let(LocalDate::ofEpochDay)
            activity.taskId.takeIf { previousDate != null && previousDate in weekStart..weekEnd }
        }
        val unfinishedTaskIds = currentTasks.values
            .asSequence()
            .filter { task -> task.status != TaskStatus.COMPLETED }
            .filter { task ->
                task.plannedDate?.let { it in weekStart..weekEnd } == true ||
                    task.deadline?.let { it in weekStart..weekEnd } == true ||
                    task.id in postponedFromThisWeekIds
            }
            .mapTo(mutableSetOf()) { it.id }
        val denominator = (completedTaskIds + unfinishedTaskIds).size
        val completionRate = if (denominator == 0) {
            null
        } else {
            (completedTaskIds.size * 100.0 / denominator).roundToInt()
        }

        val completionsByDate = firstCompletionByTask
            .groupingBy { (_, date) -> date }
            .eachCount()
        val dailyCompletions = (0L..6L).map { offset ->
            val date = weekStart.plusDays(offset)
            DailyTaskCompletions(date, completionsByDate[date] ?: 0)
        }

        val recordedDurations = completionEvents.mapNotNull { (activity, _) ->
            activity.actualDurationMinutes?.takeIf { it > 0 }?.toLong()
        }
        val comparisonEvents = completionEvents.mapNotNull { (activity, _) ->
            val actual = activity.actualDurationMinutes?.takeIf { it > 0 } ?: return@mapNotNull null
            val estimated = activity.estimatedDurationMinutes.takeIf { it > 0 } ?: return@mapNotNull null
            actual.toLong() to estimated.toLong()
        }
        val recordedFocusMinutes = recordedDurations.sum()
        val actualComparisonMinutes = comparisonEvents.sumOf { it.first }
        val estimatedComparisonMinutes = comparisonEvents.sumOf { it.second }

        val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(weekStartsOn))
        val comparisonDays = when {
            weekStart > currentWeekStart -> 0
            weekStart < currentWeekStart -> 7
            else -> (today.toEpochDay() - currentWeekStart.toEpochDay() + 1).toInt()
        }
        val previousWeekStart = weekStart.minusWeeks(1)
        val previousWeekEnd = if (comparisonDays == 0) {
            previousWeekStart.minusDays(1)
        } else {
            previousWeekStart.plusDays(comparisonDays - 1L)
        }
        val previousWeekActivities = datedActivities.filter { (_, date) ->
            comparisonDays > 0 && date >= previousWeekStart && date <= previousWeekEnd
        }
        val previousWeekCompletedTaskCount = if (previousWeekActivities.isEmpty()) {
            null
        } else {
            previousWeekActivities
                .filter { (activity, _) -> activity.type == COMPLETED }
                .map { (activity, _) -> activity.taskId }
                .toSet()
                .size
        }
        val completedTaskChange = previousWeekCompletedTaskCount?.let {
            completedTaskIds.size - it
        }

        val measuredDates = (0L..6L)
            .map(weekStart::plusDays)
            .filter { date -> !date.isAfter(today) }
        val measuredCounts = measuredDates.associateWith { date ->
            completionsByDate[date] ?: 0
        }
        val activeWeekdays = measuredCounts.filterValues { it > 0 }.keys.map { it.dayOfWeek }.toSet()
        val hasSufficientPatternData = completedTaskIds.size >= MIN_PATTERN_COMPLETIONS &&
            activeWeekdays.size >= MIN_PATTERN_WEEKDAYS &&
            measuredCounts.isNotEmpty()
        val busiestWeekdays = measuredCounts.maxValueWeekdays()
        val leastBusyWeekdays = measuredCounts.minValueWeekdays()

        return ReflectionWeekSummary(
            weekStart = weekStart,
            weekEnd = weekEnd,
            completedTaskCount = completedTaskIds.size,
            postponedTaskCount = postponedTaskIds.size,
            unfinishedTaskCount = unfinishedTaskIds.size,
            completionRatePercent = completionRate,
            completionRateDenominator = denominator,
            dailyCompletions = dailyCompletions,
            recordedFocusMinutes = recordedFocusMinutes,
            averageFocusMinutes = recordedDurations.takeIf { it.isNotEmpty() }
                ?.let { recordedFocusMinutes / it.size },
            estimatedComparisonMinutes = estimatedComparisonMinutes.takeIf { comparisonEvents.isNotEmpty() },
            actualComparisonMinutes = actualComparisonMinutes.takeIf { comparisonEvents.isNotEmpty() },
            focusSessionCount = recordedDurations.size,
            comparisonSessionCount = comparisonEvents.size,
            previousWeekCompletedTaskCount = previousWeekCompletedTaskCount,
            weekOverWeekChange = completedTaskChange,
            busiestWeekdays = busiestWeekdays,
            leastBusyWeekdays = leastBusyWeekdays,
            hasSufficientPatternData = hasSufficientPatternData,
            hasTasks = tasks.isNotEmpty(),
            hasActivity = thisWeekActivities.isNotEmpty(),
            hasHistory = activities.isNotEmpty()
        )
    }

    fun observations(summary: ReflectionWeekSummary): List<String> = buildList {
        if (summary.hasNoTasksOrHistory) {
            add("Create a task to start building your reflection history.")
            return@buildList
        }

        if (summary.completedTaskCount == 0) {
            add("No tasks have been completed this week yet. Your completed tasks will appear here.")
        }

        when (summary.weekOverWeekChange) {
            null -> add("There isn't enough activity from the previous week to compare yet.")
            in 1..Int.MAX_VALUE -> add("You completed more tasks this week than during the same days last week.")
            in Int.MIN_VALUE until 0 -> add("You completed fewer tasks this week than during the same days last week. This is just one week's snapshot.")
            else -> add("Your completion count is holding steady compared with the same days last week.")
        }

        if (summary.hasSufficientPatternData) {
            val busiest = summary.busiestWeekdays
            if (busiest.size == 1) {
                add("You completed the most tasks on ${busiest.single().displayName()}.")
            } else if (busiest.isNotEmpty()) {
                add("Your highest completion count was shared across ${busiest.displayNames()}.")
            }
        } else {
            add("A little more activity across different weekdays will help reveal your patterns.")
        }

        if (summary.postponedTaskCount > 0) {
            val noun = if (summary.postponedTaskCount == 1) "task" else "tasks"
            add("You postponed ${summary.postponedTaskCount} $noun this week; review their plans when you're ready.")
        }
    }

    private fun Map<LocalDate, Int>.maxValueWeekdays(): List<DayOfWeek> {
        val maximum = values.maxOrNull() ?: return emptyList()
        return filterValues { it == maximum }.keys.sorted().map { it.dayOfWeek }
    }

    private fun Map<LocalDate, Int>.minValueWeekdays(): List<DayOfWeek> {
        val minimum = values.minOrNull() ?: return emptyList()
        return filterValues { it == minimum }.keys.sorted().map { it.dayOfWeek }
    }

    private fun DayOfWeek.displayName(): String =
        getDisplayName(TextStyle.FULL, Locale.getDefault())

    private fun List<DayOfWeek>.displayNames(): String = joinToString(", ") { it.displayName() }

    private const val COMPLETED = "COMPLETED"
    private const val POSTPONED = "POSTPONED"
    private const val MIN_PATTERN_COMPLETIONS = 5
    private const val MIN_PATTERN_WEEKDAYS = 3
}
