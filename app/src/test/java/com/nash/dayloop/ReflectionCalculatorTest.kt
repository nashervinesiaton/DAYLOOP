package com.nash.dayloop

import com.nash.dayloop.data.ReflectionCalculator
import com.nash.dayloop.data.local.TaskActivityEntity
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class ReflectionCalculatorTest {
    private val zone = ZoneId.of("America/Los_Angeles")
    private val monday = LocalDate.of(2026, 6, 8)
    private val today = monday.plusDays(2)

    @Test
    fun weeklyCompletedTasksAreCountedOncePerTask() {
        val summary = calculate(
            activities = listOf(
                activity("task-1", monday, actual = 20),
                activity("task-1", monday.plusDays(1), actual = 15),
                activity("task-1", monday.plusDays(1), type = "STATUS_CHANGED"),
                activity("task-2", monday.plusDays(2))
            )
        )

        assertEquals(2, summary.completedTaskCount)
        assertEquals(2, summary.dailyCompletions.sumOf { it.taskCount })
        assertEquals(1, summary.dailyCompletions.first { it.date == monday }.taskCount)
        assertEquals(0, summary.dailyCompletions.first { it.date == monday.plusDays(1) }.taskCount)
    }

    @Test
    fun completionRateUsesDistinctCompletedAndScheduledOpenTasks() {
        val summary = calculate(
            tasks = listOf(
                task("completed-and-reopened", monday),
                task("still-open", monday.plusDays(1)),
                task("outside-week", monday.plusWeeks(1))
            ),
            activities = listOf(activity("completed-and-reopened", monday))
        )

        assertEquals(1, summary.completedTaskCount)
        assertEquals(2, summary.unfinishedTaskCount)
        assertEquals(2, summary.completionRateDenominator)
        assertEquals(50, summary.completionRatePercent)
    }

    @Test
    fun postponedTasksAreDeduplicatedAndDeletedTasksAreExcluded() {
        val summary = calculate(
            tasks = listOf(task("active", monday.plusWeeks(1))),
            activities = listOf(
                activity("active", monday, type = "POSTPONED", previousPlannedDate = monday),
                activity("active", monday.plusDays(1), type = "POSTPONED", previousPlannedDate = monday),
                activity("deleted", monday, type = "POSTPONED", previousPlannedDate = monday)
            )
        )

        assertEquals(1, summary.postponedTaskCount)
        assertEquals(1, summary.unfinishedTaskCount)
    }

    @Test
    fun weekBoundariesIncludeMondayAndSundayButExcludeAdjacentDays() {
        val summary = calculate(
            today = monday.plusWeeks(1),
            activities = listOf(
                activity("before", monday.minusDays(1)),
                activity("monday", monday),
                activity("sunday", monday.plusDays(6)),
                activity("next-monday", monday.plusDays(7))
            )
        )

        assertEquals(2, summary.completedTaskCount)
        assertEquals(1, summary.dailyCompletions.first().taskCount)
        assertEquals(1, summary.dailyCompletions.last().taskCount)
        assertEquals(monday.plusDays(6), summary.weekEnd)
    }

    @Test
    fun actualAndEstimatedDurationsUseOnlyMatchingRecordedSessions() {
        val summary = calculate(
            activities = listOf(
                activity("one", monday, actual = 25, estimated = 30),
                activity("two", monday.plusDays(1), actual = 35, estimated = 30),
                activity("missing", monday.plusDays(1), estimated = 40),
                activity("bad-estimate", monday.plusDays(2), actual = 10, estimated = 0)
            )
        )

        assertEquals(70L, summary.recordedFocusMinutes)
        assertEquals(23L, summary.averageFocusMinutes)
        assertEquals(60L, summary.estimatedComparisonMinutes)
        assertEquals(60L, summary.actualComparisonMinutes)
        assertEquals(3, summary.focusSessionCount)
        assertEquals(2, summary.comparisonSessionCount)
    }

    @Test
    fun missingAndInvalidActualDurationsDoNotCreateFocusTime() {
        val summary = calculate(
            activities = listOf(
                activity("missing", monday),
                activity("zero", monday.plusDays(1), actual = 0),
                activity("negative", monday.plusDays(1), actual = -5),
                activity("without-estimate", monday.plusDays(2), actual = 15, estimated = 0)
            )
        )

        assertEquals(15L, summary.recordedFocusMinutes)
        assertEquals(15L, summary.averageFocusMinutes)
        assertEquals(1, summary.focusSessionCount)
        assertEquals(0, summary.comparisonSessionCount)
        assertNull(summary.estimatedComparisonMinutes)
    }

    @Test
    fun currentWeekComparisonUsesTheSameElapsedWeekdays() {
        val summary = calculate(
            activities = listOf(
                activity("current-1", monday),
                activity("current-2", today),
                activity("previous-1", monday.minusWeeks(1)),
                activity("previous-2", monday.minusWeeks(1)),
                activity("previous-3", monday.minusDays(6)),
                activity("outside-comparison", monday.minusDays(4))
            )
        )

        assertEquals(2, summary.completedTaskCount)
        assertEquals(3, summary.previousWeekCompletedTaskCount)
        assertEquals(-1, summary.weekOverWeekChange)
    }

    @Test
    fun sundayWeekUsesSundayBoundariesAndElapsedComparisonDays() {
        val sunday = monday.minusDays(1)
        val summary = ReflectionCalculator.calculate(
            weekStart = sunday,
            today = sunday.plusDays(3),
            tasks = emptyList(),
            activities = listOf(
                activity("current-sunday", sunday),
                activity("current-wednesday", sunday.plusDays(3)),
                activity("previous-sunday", sunday.minusWeeks(1)),
                activity("previous-wednesday", sunday.minusWeeks(1).plusDays(3)),
                activity("outside-comparison", sunday.minusWeeks(1).plusDays(4))
            ),
            zoneId = zone,
            weekStartsOn = DayOfWeek.SUNDAY
        )

        assertEquals(sunday, summary.weekStart)
        assertEquals(sunday.plusDays(6), summary.weekEnd)
        assertEquals(2, summary.completedTaskCount)
        assertEquals(2, summary.previousWeekCompletedTaskCount)
        assertEquals(1, summary.dailyCompletions.first().taskCount)
        assertEquals(
            1,
            summary.dailyCompletions.first { it.date == sunday.plusDays(3) }.taskCount
        )
    }

    @Test
    fun emptyDataHasNoRateOrInventedChartValues() {
        val summary = calculate()

        assertTrue(summary.hasNoTasksOrHistory)
        assertEquals(0, summary.completedTaskCount)
        assertEquals(0, summary.postponedTaskCount)
        assertEquals(0, summary.unfinishedTaskCount)
        assertNull(summary.completionRatePercent)
        assertNull(summary.previousWeekCompletedTaskCount)
        assertTrue(summary.dailyCompletions.all { it.taskCount == 0 })
        assertFalse(summary.hasSufficientPatternData)
    }

    @Test
    fun completedTasksWithoutTimestampedHistoryAreNotCounted() {
        val summary = calculate(
            tasks = listOf(task("legacy", monday, status = TaskStatus.COMPLETED))
        )

        assertEquals(0, summary.completedTaskCount)
        assertEquals(0, summary.dailyCompletions.sumOf { it.taskCount })
    }

    @Test
    fun weekdayPatternsRequireEnoughRecordedActivity() {
        val summary = calculate(
            today = monday.plusDays(6),
            activities = listOf(
                activity("monday-1", monday),
                activity("tuesday-1", monday.plusDays(1)),
                activity("wednesday-1", monday.plusDays(2)),
                activity("wednesday-2", monday.plusDays(2)),
                activity("wednesday-3", monday.plusDays(2))
            )
        )

        assertTrue(summary.hasSufficientPatternData)
        assertEquals(listOf(DayOfWeek.WEDNESDAY), summary.busiestWeekdays)
        assertTrue(
            summary.leastBusyWeekdays.containsAll(
                listOf(
                    DayOfWeek.THURSDAY,
                    DayOfWeek.FRIDAY,
                    DayOfWeek.SATURDAY,
                    DayOfWeek.SUNDAY
                )
            )
        )
    }

    private fun calculate(
        tasks: List<TaskItem> = emptyList(),
        activities: List<TaskActivityEntity> = emptyList(),
        today: LocalDate = this.today,
        weekStartsOn: DayOfWeek = DayOfWeek.MONDAY
    ) = ReflectionCalculator.calculate(
        monday,
        today,
        tasks,
        activities,
        zone,
        weekStartsOn
    )

    private fun task(
        id: String,
        plannedDate: LocalDate?,
        status: TaskStatus = TaskStatus.TODO
    ) = TaskItem(
        id = id,
        title = id,
        status = status,
        plannedDate = plannedDate
    )

    private fun activity(
        taskId: String,
        date: LocalDate,
        type: String = "COMPLETED",
        actual: Int? = null,
        estimated: Int = 30,
        previousPlannedDate: LocalDate? = null
    ) = TaskActivityEntity(
        id = "$taskId-${date.toEpochDay()}-$type-${actual ?: "none"}",
        taskId = taskId,
        taskTitle = taskId,
        type = type,
        occurredAtEpochMillis = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
        fromStatus = null,
        toStatus = null,
        previousPlannedDateEpochDay = previousPlannedDate?.toEpochDay(),
        plannedDateEpochDay = null,
        estimatedDurationMinutes = estimated,
        actualDurationMinutes = actual
    )
}
