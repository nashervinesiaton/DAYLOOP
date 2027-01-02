package com.nash.dayloop

import com.nash.dayloop.data.DemoDatasetFactory
import com.nash.dayloop.data.ReflectionCalculator
import com.nash.dayloop.ui.model.TaskStatus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoDatasetFactoryTest {
    private val today = LocalDate.of(2027, 1, 2)
    private val zone = ZoneId.of("UTC")

    @Test
    fun createsDeterministicMonthOfTasksWithHistoryAndFutureReminders() {
        val first = DemoDatasetFactory.create(today, zone)
        val second = DemoDatasetFactory.create(today, zone)

        assertEquals(first, second)
        assertTrue(first.tasks.size >= 40)
        assertEquals(33, first.tasks.mapNotNull { it.plannedDate }.distinct().size)
        assertTrue(first.tasks.any { it.status == TaskStatus.COMPLETED })
        assertTrue(first.tasks.any { it.status == TaskStatus.TODO && it.deadline?.isBefore(today) == true })
        assertTrue(first.tasks.any { it.status == TaskStatus.IN_PROGRESS })
        assertTrue(first.tasks.map { it.category }.distinct().size >= 5)
        assertEquals(3, first.reminders.size)
        assertTrue(first.reminders.all { it.scheduledAtEpochMillis > today.atStartOfDay(zone).toInstant().toEpochMilli() })
        assertTrue(first.reminders.all { it.taskId in first.tasks.map { task -> task.id } })
    }

    @Test
    fun historySupportsReflectionInsightsWithoutChangingCalculations() {
        val dataset = DemoDatasetFactory.create(today, zone)
        val completionActivities = dataset.activities.filter { it.type == "COMPLETED" }
        val postponedActivities = dataset.activities.filter { it.type == "POSTPONED" }

        assertTrue(completionActivities.size >= 20)
        assertTrue(completionActivities.all { it.actualDurationMinutes != null && it.actualDurationMinutes > 0 })
        assertTrue(postponedActivities.size >= 3)
        assertTrue(postponedActivities.all {
            it.plannedDateEpochDay!! > it.previousPlannedDateEpochDay!!
        })
        assertTrue(dataset.tasks.filter { it.status == TaskStatus.COMPLETED }.all {
            it.completedAt != null && it.actualDurationMinutes != null
        })

        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val summary = ReflectionCalculator.calculate(
            weekStart = weekStart,
            today = today,
            tasks = dataset.tasks,
            activities = dataset.activities,
            zoneId = zone
        )

        assertTrue(summary.hasSufficientPatternData)
        assertTrue(summary.focusSessionCount > 0)
        assertTrue(summary.recordedFocusMinutes > 0)
        assertTrue(summary.postponedTaskCount > 0)
        assertNotNull(summary.weekOverWeekChange)
        assertFalse(summary.hasNoTasksOrHistory)
    }
}
