package com.nash.dayloop

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nash.dayloop.data.TaskRepository
import com.nash.dayloop.data.local.DayloopDatabase
import com.nash.dayloop.ui.model.SubtaskItem
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class TaskRepositoryInstrumentedTest {
    @Test
    fun sampleInitializationIsIdempotentAndObservable() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "seed-test-${UUID.randomUUID()}.db"
        val database = createDatabase(context, databaseName)
        val repository = TaskRepository(database.taskDao())
        val samples = listOf(
            TaskItem(
                id = "seed-test-1",
                title = "Seed task",
                status = TaskStatus.COMPLETED,
                subtasks = listOf(SubtaskItem(id = "seed-subtask", title = "Persist subtask"))
            ),
            TaskItem(id = "seed-test-2", title = "Second seed task")
        )

        try {
            repository.initialize(samples)
            assertEquals(
                samples.map { it.id }.toSet(),
                repository.tasks.first { it.size == samples.size }.map { it.id }.toSet()
            )
            assertEquals("Persist subtask", repository.getTaskById("seed-test-1")?.subtasks?.single()?.title)
            assertNull(repository.getTaskById("seed-test-1")?.completedAt)
            assertTrue(repository.getTaskActivities("seed-test-1").isEmpty())

            repository.initialize(samples)
            assertEquals(samples.map { it.id }.toSet(), repository.getTasks().map { it.id }.toSet())

            samples.forEach { repository.deleteTask(it.id) }
            repository.initialize(samples)
            assertTrue(repository.getTasks().isEmpty())
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun taskChangesAndActivityHistoryPersist() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "task-test-${UUID.randomUUID()}.db"
        var database = createDatabase(context, databaseName)
        var repository = TaskRepository(database.taskDao())
        val taskId = "repository-test-${UUID.randomUUID()}"
        val initialDate = LocalDate.of(2026, 12, 24)
        val postponedDate = initialDate.plusDays(1)

        try {
            repository.insertTask(
                TaskItem(
                    id = taskId,
                    title = "Initial title",
                    plannedDate = initialDate,
                    scheduledTime = LocalTime.of(14, 30)
                )
            )

            val inserted = repository.getTaskById(taskId)
            assertNotNull(inserted)
            assertEquals(initialDate, inserted?.plannedDate)
            assertEquals(LocalTime.of(14, 30), inserted?.scheduledTime)

            repository.updateTask(
                requireNotNull(inserted).copy(
                    title = "Updated title",
                    status = TaskStatus.COMPLETED,
                    plannedDate = postponedDate,
                    actualDurationMinutes = 12
                )
            )

            val updated = repository.getTaskById(taskId)
            assertEquals("Updated title", updated?.title)
            assertEquals(TaskStatus.COMPLETED, updated?.status)
            assertEquals(postponedDate, updated?.plannedDate)
            assertNotNull(updated?.completedAt)
            assertEquals(12, updated?.actualDurationMinutes)

            val activities = repository.getTaskActivities(taskId)
            assertTrue(activities.any { it.type == "COMPLETED" })
            assertTrue(activities.any { it.type == "POSTPONED" })

            database.close()
            database = createDatabase(context, databaseName)
            repository = TaskRepository(database.taskDao())
            assertEquals("Updated title", repository.getTaskById(taskId)?.title)
            assertEquals(LocalTime.of(14, 30), repository.getTaskById(taskId)?.scheduledTime)
            assertEquals(2, repository.getTaskActivities(taskId).size)

            repository.deleteTask(taskId)
            assertNull(repository.getTaskById(taskId))
            assertEquals(2, repository.getTaskActivities(taskId).size)
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun undoingCompletionAndPostponementRestoresTaskAndRemovesTheirHistory() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "task-undo-test-${UUID.randomUUID()}.db"
        val database = createDatabase(context, databaseName)
        val repository = TaskRepository(database.taskDao())
        val original = TaskItem(
            id = "undo-test-${UUID.randomUUID()}",
            title = "Review design",
            plannedDate = LocalDate.of(2026, 12, 24)
        )

        try {
            repository.insertTask(original)
            val activityIds = repository.updateTaskForUndo(
                original.copy(
                    status = TaskStatus.COMPLETED,
                    plannedDate = original.plannedDate?.plusDays(1),
                    actualDurationMinutes = 20
                )
            )

            assertEquals(2, activityIds.size)
            assertEquals(2, repository.getTaskActivities(original.id).size)

            repository.undoTaskUpdate(original, activityIds)

            val restored = repository.getTaskById(original.id)
            assertEquals(TaskStatus.TODO, restored?.status)
            assertEquals(original.plannedDate, restored?.plannedDate)
            assertNull(restored?.completedAt)
            assertNull(restored?.actualDurationMinutes)
            assertTrue(repository.getTaskActivities(original.id).isEmpty())
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    private fun createDatabase(context: Context, name: String): DayloopDatabase =
        Room.databaseBuilder<DayloopDatabase>(context.applicationContext, name)
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
}
