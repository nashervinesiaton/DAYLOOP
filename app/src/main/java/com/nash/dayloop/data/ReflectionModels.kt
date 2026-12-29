package com.nash.dayloop.data

import java.time.DayOfWeek
import java.time.LocalDate

data class DailyTaskCompletions(
    val date: LocalDate,
    val taskCount: Int
)

data class ReflectionWeekSummary(
    val isLoading: Boolean = false,
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    val completedTaskCount: Int,
    val postponedTaskCount: Int,
    val unfinishedTaskCount: Int,
    val completionRatePercent: Int?,
    val completionRateDenominator: Int,
    val dailyCompletions: List<DailyTaskCompletions>,
    val recordedFocusMinutes: Long,
    val averageFocusMinutes: Long?,
    val estimatedComparisonMinutes: Long?,
    val actualComparisonMinutes: Long?,
    val focusSessionCount: Int,
    val comparisonSessionCount: Int,
    val previousWeekCompletedTaskCount: Int?,
    val weekOverWeekChange: Int?,
    val busiestWeekdays: List<DayOfWeek>,
    val leastBusyWeekdays: List<DayOfWeek>,
    val hasSufficientPatternData: Boolean,
    val hasTasks: Boolean,
    val hasActivity: Boolean,
    val hasHistory: Boolean
) {
    val hasNoTasksOrHistory: Boolean
        get() = !hasTasks && !hasHistory
}
