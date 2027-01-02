package com.nash.dayloop

import com.nash.dayloop.ui.model.FlowEnergy
import com.nash.dayloop.ui.model.SubtaskItem
import com.nash.dayloop.ui.model.TaskFlexibility
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskPriority
import com.nash.dayloop.ui.model.TaskSortOption
import com.nash.dayloop.ui.model.TaskStatus
import com.nash.dayloop.ui.model.TaskStatusFilter
import com.nash.dayloop.ui.tasks.DayloopTasksStateHolder
import com.nash.dayloop.data.reminders.TaskReminderSaveResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlinx.coroutines.runBlocking

class TasksStateHolderTest {

    @Test
    fun plannedDateChange_doesNotModifyDeadline() {
        val wednesday = LocalDate.of(2026, 12, 23)
        val thursday = LocalDate.of(2026, 12, 24)
        val friday = LocalDate.of(2026, 12, 25)
        val initial = TaskItem(
            id = "t1",
            title = "Prepare report",
            plannedDate = wednesday,
            deadline = friday,
            priority = TaskPriority.HIGH
        )
        val holder = DayloopTasksStateHolder(listOf(initial))

        holder.updateTask(initial.copy(plannedDate = thursday))
        val updated = holder.findTask("t1")

        assertNotNull(updated)
        assertEquals(thursday, updated?.plannedDate)
        assertEquals(friday, updated?.deadline)
    }

    @Test
    fun createEditToggleDelete_workAsExpected() {
        val holder = DayloopTasksStateHolder(emptyList())
        val created = TaskItem(
            id = "new-1",
            title = "Ship feature",
            description = "Final polish",
            category = "Work",
            priority = TaskPriority.URGENT,
            status = TaskStatus.TODO,
            durationMinutes = 60,
            energy = FlowEnergy.HIGH,
            flexibility = TaskFlexibility.FIXED,
            subtasks = listOf(SubtaskItem(id = "s1", title = "Verify build"))
        )

        holder.addTask(created)
        assertEquals(1, holder.tasks.size)

        holder.toggleSubtask("new-1", "s1")
        assertTrue(holder.findTask("new-1")?.subtasks?.first()?.isCompleted == true)

        holder.updateTaskStatus("new-1", TaskStatus.IN_PROGRESS)
        assertEquals(TaskStatus.IN_PROGRESS, holder.findTask("new-1")?.status)

        holder.toggleTaskCompletion("new-1")
        assertTrue(holder.findTask("new-1")?.isCompleted == true)

        holder.toggleTaskCompletion("new-1")
        assertFalse(holder.findTask("new-1")?.isCompleted == true)

        holder.deleteTask("new-1")
        assertNull(holder.findTask("new-1"))
        assertTrue(holder.tasks.isEmpty())
    }

    @Test
    fun actionAndUndoUpdateInMemoryTask() = runBlocking {
        val original = TaskItem(
            id = "undo-task",
            title = "Review notes",
            plannedDate = LocalDate.of(2026, 12, 24)
        )
        val holder = DayloopTasksStateHolder(listOf(original))
        val postponed = original.copy(plannedDate = original.plannedDate?.plusDays(1))

        val activityIds = holder.updateTaskAndWait(postponed)
        assertNotNull(activityIds)
        assertEquals(postponed.plannedDate, holder.findTask(original.id)?.plannedDate)

        assertTrue(holder.undoTaskUpdate(original, requireNotNull(activityIds)))
        assertEquals(original.plannedDate, holder.findTask(original.id)?.plannedDate)
    }

    @Test
    fun savingSameNewTaskIdAgainUpdatesInsteadOfDuplicating() = runBlocking {
        val holder = DayloopTasksStateHolder(emptyList())
        val task = TaskItem(id = "new-task", title = "Write report")

        assertEquals(TaskReminderSaveResult.Saved, holder.saveTask(task, emptyList()))
        assertEquals(
            TaskReminderSaveResult.Saved,
            holder.saveTask(task.copy(title = "Write final report"), emptyList())
        )

        assertEquals(1, holder.tasks.size)
        assertEquals("Write final report", holder.tasks.single().title)
    }

    @Test
    fun searchFilterAndSort_workCorrectly() {
        val t1 = TaskItem(
            id = "1",
            title = "Alpha task",
            priority = TaskPriority.LOW,
            status = TaskStatus.TODO,
            durationMinutes = 45,
            deadline = LocalDate.of(2026, 12, 30)
        )
        val t2 = TaskItem(
            id = "2",
            title = "Beta urgent",
            priority = TaskPriority.URGENT,
            status = TaskStatus.IN_PROGRESS,
            durationMinutes = 15,
            deadline = LocalDate.of(2026, 12, 26)
        )
        val t3 = TaskItem(
            id = "3",
            title = "Gamma done",
            priority = TaskPriority.HIGH,
            status = TaskStatus.COMPLETED,
            durationMinutes = 20
        )
        val holder = DayloopTasksStateHolder(listOf(t1, t2, t3))

        // Default sort: Priority desc, incomplete first
        assertEquals(listOf("2", "1", "3"), holder.filteredTasks().map { it.id })

        // Status filter
        holder.updateStatusFilter(TaskStatusFilter.IN_PROGRESS)
        assertEquals(listOf("2"), holder.filteredTasks().map { it.id })

        // Priority filter
        holder.updateStatusFilter(TaskStatusFilter.ALL)
        holder.updatePriorityFilter(TaskPriority.URGENT)
        assertEquals(listOf("2"), holder.filteredTasks().map { it.id })

        // Search
        holder.updatePriorityFilter(null)
        holder.updateSearchQuery("alpha")
        assertEquals(listOf("1"), holder.filteredTasks().map { it.id })

        // Sort by duration
        holder.clearFilters()
        holder.updateSortOption(TaskSortOption.DURATION)
        assertEquals(listOf("2", "1", "3"), holder.filteredTasks().map { it.id })

        // Sort by title
        holder.updateSortOption(TaskSortOption.TITLE)
        assertEquals(listOf("1", "2", "3"), holder.filteredTasks().map { it.id })
    }

    @Test
    fun categoryFilter_matchesIgnoringCase_combinesWithStatus_andClears() {
        val pastWorkTask = TaskItem(
            id = "past-work",
            title = "Review notes",
            category = "Work",
            plannedDate = LocalDate.of(2020, 1, 1),
            status = TaskStatus.TODO
        )
        val futureWorkTask = TaskItem(
            id = "future-work",
            title = "Plan launch",
            category = " work ",
            plannedDate = LocalDate.of(2030, 1, 1),
            status = TaskStatus.COMPLETED
        )
        val personalTask = TaskItem(
            id = "personal",
            title = "Pick up groceries",
            category = "Personal"
        )
        val holder = DayloopTasksStateHolder(
            listOf(pastWorkTask, futureWorkTask, personalTask)
        )

        holder.updateCategoryFilter("WORK")
        assertEquals(
            setOf("past-work", "future-work"),
            holder.filteredTasks().map { it.id }.toSet()
        )
        assertTrue(holder.filterState.hasActiveFilters)

        holder.updateStatusFilter(TaskStatusFilter.COMPLETED)
        assertEquals(listOf("future-work"), holder.filteredTasks().map { it.id })

        holder.clearFilters()
        assertFalse(holder.filterState.hasActiveFilters)
        assertEquals(
            setOf("past-work", "future-work", "personal"),
            holder.filteredTasks().map { it.id }.toSet()
        )
    }
}
