package com.nash.dayloop

import android.content.Context
import android.Manifest
import android.app.NotificationManager
import android.database.sqlite.SQLiteDatabase
import android.os.SystemClock
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nash.dayloop.data.TaskReminderRepository
import com.nash.dayloop.data.TaskRepository
import com.nash.dayloop.data.DeadlineAlertRepository
import com.nash.dayloop.data.deadlines.DeadlineAlertCoordinator
import com.nash.dayloop.data.deadlines.DeadlineAlertSettings
import com.nash.dayloop.data.deadlines.DeadlineAlertTime
import com.nash.dayloop.data.deadlines.DeadlineAlertType
import com.nash.dayloop.data.local.DayloopDatabase
import com.nash.dayloop.data.local.DeadlineAlertEntity
import com.nash.dayloop.data.local.toEntity
import com.nash.dayloop.data.reminders.ReminderScheduler
import com.nash.dayloop.data.reminders.ReminderScheduleResult
import com.nash.dayloop.data.reminders.DeadlineAlertAlarmScheduler
import com.nash.dayloop.data.local.TaskReminderEntity
import com.nash.dayloop.data.reminders.ReminderAlarmScheduler
import com.nash.dayloop.data.reminders.TaskReminderCoordinator
import com.nash.dayloop.data.reminders.TaskReminderDraft
import com.nash.dayloop.data.reminders.TaskReminderSaveResult
import com.nash.dayloop.data.reminders.TaskReminderType
import com.nash.dayloop.data.settings.NotificationPreferences
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.DeadlineAlertPreference
import com.nash.dayloop.notifications.DayloopNotificationChannels
import com.nash.dayloop.notifications.DayloopNotificationManager
import com.nash.dayloop.notifications.NotificationPermissionManager
import com.nash.dayloop.notifications.NotificationPermissionStatus
import com.nash.dayloop.ui.model.TaskStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class TaskReminderCoordinatorInstrumentedTest {
    @Test
    fun notificationPreferencesPersistIndependently() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = NotificationPreferences(context)
        val oldTaskReminderSetting = preferences.areTaskRemindersEnabled()
        val oldDeadlineAlertSetting = preferences.areDeadlineAlertsEnabled()

        try {
            preferences.setTaskRemindersEnabled(false)
            preferences.setDeadlineAlertsEnabled(false)

            val reloadedPreferences = NotificationPreferences(context)
            assertFalse(reloadedPreferences.areTaskRemindersEnabled())
            assertFalse(reloadedPreferences.areDeadlineAlertsEnabled())

            reloadedPreferences.setTaskRemindersEnabled(true)
            assertTrue(reloadedPreferences.areTaskRemindersEnabled())
            assertFalse(reloadedPreferences.areDeadlineAlertsEnabled())
        } finally {
            preferences.setTaskRemindersEnabled(oldTaskReminderSetting)
            preferences.setDeadlineAlertsEnabled(oldDeadlineAlertSetting)
        }
    }

    @Test
    fun versionOneDatabaseMigratesWithoutLosingExistingTasks() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "reminder-migration-${UUID.randomUUID()}.db"
        val legacyTaskId = "preserved-v1-task"
        createVersionOneDatabase(context, databaseName, legacyTaskId)
        val database = Room.databaseBuilder<DayloopDatabase>(context.applicationContext, databaseName)
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .addMigrations(DayloopDatabase.MIGRATION_1_2, DayloopDatabase.MIGRATION_2_3)
            .build()

        try {
            val migratedTask = TaskRepository(database.taskDao()).getTaskById(legacyTaskId)
            assertEquals("Existing task", migratedTask?.title)
            assertNull(migratedTask?.scheduledTime)
            assertEquals(DeadlineAlertPreference.NONE, migratedTask?.deadlineAlertPreference)
            assertTrue(database.taskReminderDao().getActive().isEmpty())
            assertTrue(database.deadlineAlertDao().getPending().isEmpty())
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun multipleRemindersCanBeReplacedAndCompletionDoesNotReactivateThem() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "reminders-${UUID.randomUUID()}.db"
        val database = createDatabase(context, databaseName)
        val taskRepository = TaskRepository(database.taskDao())
        val reminderRepository = TaskReminderRepository(database.taskReminderDao())
        val scheduler = FakeReminderScheduler()
        val coordinator = TaskReminderCoordinator(reminderRepository, scheduler)
        val now = Instant.parse("2027-01-01T10:00:00Z").toEpochMilli()
        val task = TaskItem(
            id = "reminder-task",
            title = "Prepare presentation",
            plannedDate = LocalDate.of(2027, 1, 5),
            scheduledTime = LocalTime.of(14, 30)
        )

        try {
            taskRepository.insertTask(task)
            val first = TaskReminderDraft("reminder-a", TaskReminderType.FIVE_MINUTES_BEFORE)
            val second = TaskReminderDraft("reminder-b", TaskReminderType.ONE_HOUR_BEFORE)
            assertEquals(
                TaskReminderSaveResult.Saved,
                coordinator.saveReminders(task, listOf(first, second), now)
            )
            assertEquals(2, reminderRepository.getForTask(task.id).size)
            assertEquals(setOf(first.id, second.id), scheduler.scheduled.keys)
            val firstCreatedAt = reminderRepository.getForTask(task.id)
                .first { it.id == first.id }.createdAtEpochMillis

            assertEquals(
                TaskReminderSaveResult.Saved,
                coordinator.saveReminders(
                    task,
                    listOf(first.copy(type = TaskReminderType.FIFTEEN_MINUTES_BEFORE)),
                    now
                )
            )
            assertEquals(listOf(first.id), reminderRepository.getForTask(task.id).map { it.id })
            assertEquals(
                firstCreatedAt,
                reminderRepository.getForTask(task.id).single().createdAtEpochMillis
            )
            assertTrue(second.id in scheduler.cancelled)
            assertEquals(setOf(first.id), scheduler.scheduled.keys)

            val completed = task.copy(status = TaskStatus.COMPLETED)
            taskRepository.updateTask(completed)
            coordinator.onTaskUpdated(task, completed, now)
            assertFalse(reminderRepository.getForTask(task.id).single().isActive)
            assertTrue(scheduler.scheduled.isEmpty())

            val reopened = completed.copy(status = TaskStatus.TODO)
            taskRepository.updateTask(reopened)
            coordinator.onTaskUpdated(completed, reopened, now)
            assertFalse(reminderRepository.getForTask(task.id).single().isActive)
            assertTrue(scheduler.scheduled.isEmpty())

            coordinator.cancelForTask(task.id)
            taskRepository.deleteTask(task.id)
            assertTrue(reminderRepository.getForTask(task.id).isEmpty())
            assertTrue(first.id in scheduler.cancelled)
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun pastTimesAndMissingExactAlarmAccessDoNotPersistActiveReminders() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "reminder-validation-${UUID.randomUUID()}.db"
        val database = createDatabase(context, databaseName)
        val taskRepository = TaskRepository(database.taskDao())
        val reminderRepository = TaskReminderRepository(database.taskReminderDao())
        val scheduler = FakeReminderScheduler()
        val coordinator = TaskReminderCoordinator(reminderRepository, scheduler)
        val now = Instant.parse("2027-01-01T10:00:00Z").toEpochMilli()
        val pastTask = TaskItem(
            id = "past-reminder-task",
            title = "Past schedule",
            plannedDate = LocalDate.of(2027, 1, 1),
            scheduledTime = LocalTime.of(9, 0)
        )
        val futureTask = pastTask.copy(
            id = "exact-access-task",
            plannedDate = LocalDate.of(2027, 1, 5)
        )

        try {
            taskRepository.insertTask(pastTask)
            taskRepository.insertTask(futureTask)
            assertTrue(
                coordinator.saveReminders(
                    pastTask,
                    listOf(TaskReminderDraft("past", TaskReminderType.AT_SCHEDULED_TIME)),
                    now
                ) is TaskReminderSaveResult.Invalid
            )
            assertTrue(reminderRepository.getForTask(pastTask.id).isEmpty())

            scheduler.exactAlarmAccess = false
            assertEquals(
                TaskReminderSaveResult.ExactAlarmPermissionRequired,
                coordinator.saveReminders(
                    futureTask,
                    listOf(TaskReminderDraft("exact", TaskReminderType.AT_SCHEDULED_TIME)),
                    now
                )
            )
            assertTrue(reminderRepository.getForTask(futureTask.id).single().isActive)
            assertTrue(scheduler.scheduled.isEmpty())
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun pendingRemindersRestoreIdempotentlyAfterRestart() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "reminder-restore-${UUID.randomUUID()}.db"
        val database = createDatabase(context, databaseName)
        val taskRepository = TaskRepository(database.taskDao())
        val reminderRepository = TaskReminderRepository(database.taskReminderDao())
        val scheduler = FakeReminderScheduler()
        val coordinator = TaskReminderCoordinator(reminderRepository, scheduler)
        val now = Instant.parse("2027-01-01T10:00:00Z").toEpochMilli()
        val task = TaskItem(
            id = "restore-task",
            title = "Restore alarm",
            plannedDate = LocalDate.of(2027, 1, 5),
            scheduledTime = LocalTime.of(14, 30)
        )

        try {
            taskRepository.insertTask(task)
            coordinator.saveReminders(
                task,
                listOf(TaskReminderDraft("restore-id", TaskReminderType.AT_SCHEDULED_TIME)),
                now
            )
            val restoredScheduler = FakeReminderScheduler()
            val restoredCoordinator = TaskReminderCoordinator(reminderRepository, restoredScheduler)
            val taskLookup: suspend (String) -> TaskItem? = taskRepository::getTaskById

            restoredCoordinator.restorePending(taskLookup, now, ZoneId.of("UTC"))
            restoredCoordinator.restorePending(taskLookup, now, ZoneId.of("UTC"))

            assertEquals(setOf("restore-id"), restoredScheduler.scheduled.keys)
            assertEquals(2, restoredScheduler.scheduleCalls)
            assertTrue(reminderRepository.getForTask(task.id).single().isActive)
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun disablingTaskRemindersKeepsRecordsAndReenableRestoresOnce() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "reminder-preferences-${UUID.randomUUID()}.db"
        val database = createDatabase(context, databaseName)
        val taskRepository = TaskRepository(database.taskDao())
        val reminderRepository = TaskReminderRepository(database.taskReminderDao())
        val scheduler = FakeReminderScheduler()
        var notificationsEnabled = false
        val coordinator = TaskReminderCoordinator(
            reminderRepository,
            scheduler,
            taskRemindersEnabled = { notificationsEnabled }
        )
        val now = Instant.parse("2027-01-01T10:00:00Z").toEpochMilli()
        val customTime = now + 60_000
        val task = TaskItem(id = "paused-reminders-task", title = "Keep this reminder")
        val draft = TaskReminderDraft(
            id = "paused-custom-reminder",
            type = TaskReminderType.CUSTOM,
            customAtEpochMillis = customTime
        )

        try {
            taskRepository.insertTask(task)
            assertEquals(
                TaskReminderSaveResult.Saved,
                coordinator.saveReminders(task, listOf(draft), now)
            )
            val stored = reminderRepository.getForTask(task.id).single()
            assertTrue(stored.isActive)
            assertEquals(customTime, stored.scheduledAtEpochMillis)
            assertTrue(scheduler.scheduled.isEmpty())

            coordinator.cancelPendingAlarms()
            assertEquals(listOf(stored), reminderRepository.getForTask(task.id))

            assertTrue(
                coordinator.restorePending(
                    taskRepository::getTaskById,
                    now,
                    ZoneId.of("UTC")
                )
            )
            assertTrue(scheduler.scheduled.isEmpty())

            notificationsEnabled = true
            repeat(2) {
                assertTrue(
                    coordinator.restorePending(
                        taskRepository::getTaskById,
                        now,
                        ZoneId.of("UTC")
                    )
                )
            }
            assertEquals(setOf(draft.id), scheduler.scheduled.keys)
            assertEquals(2, scheduler.scheduleCalls)
            assertEquals(customTime, scheduler.scheduled[draft.id])
            assertEquals(listOf(stored), reminderRepository.getForTask(task.id))
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun deadlineAlertPreferencesCalculateDistinctTimesAndAvoidDuplicates() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "deadline-alerts-${UUID.randomUUID()}.db"
        val database = createDatabase(context, databaseName)
        val taskRepository = TaskRepository(database.taskDao())
        val alertRepository = DeadlineAlertRepository(database.deadlineAlertDao())
        val scheduler = FakeDeadlineAlertScheduler()
        val settings = DeadlineAlertSettings(context).apply { setEnabled(true) }
        val coordinator = DeadlineAlertCoordinator(alertRepository, scheduler, settings)
        val now = Instant.parse("2027-01-01T10:00:00Z").toEpochMilli()
        val task = TaskItem(
            id = "deadline-task",
            title = "Submit report",
            scheduledTime = LocalTime.of(15, 0),
            deadline = LocalDate.of(2027, 1, 5),
            deadlineAlertPreference = DeadlineAlertPreference.BOTH
        )

        try {
            taskRepository.insertTask(task)
            assertTrue(coordinator.saveForTask(task, now, ZoneId.of("UTC")))
            val savedAlerts = alertRepository.getForTask(task.id)
            assertEquals(2, savedAlerts.size)
            assertEquals(
                Instant.parse("2027-01-04T15:00:00Z").toEpochMilli(),
                savedAlerts.single { it.type == DeadlineAlertType.DAY_BEFORE.name }.scheduledAtEpochMillis
            )
            assertEquals(
                Instant.parse("2027-01-05T15:00:00Z").toEpochMilli(),
                savedAlerts.single { it.type == DeadlineAlertType.DEADLINE_DATE.name }.scheduledAtEpochMillis
            )
            assertTrue(coordinator.saveForTask(task, now, ZoneId.of("UTC")))
            assertEquals(2, scheduler.scheduled.size)
            assertEquals(
                Instant.parse("2027-01-04T09:00:00Z").toEpochMilli(),
                DeadlineAlertTime.calculate(
                    task.copy(scheduledTime = null),
                    DeadlineAlertType.DAY_BEFORE,
                    ZoneId.of("UTC")
                )
            )
            val dayBeforeId = DeadlineAlertCoordinator.alertId(task.id, DeadlineAlertType.DAY_BEFORE)
            assertTrue(coordinator.markFired(dayBeforeId)?.isFired == true)
            assertTrue(coordinator.saveForTask(task, now, ZoneId.of("UTC")))
            assertTrue(alertRepository.getForTask(task.id).single { it.id == dayBeforeId }.isFired)
            assertEquals(
                setOf(DeadlineAlertCoordinator.alertId(task.id, DeadlineAlertType.DEADLINE_DATE)),
                scheduler.scheduled.keys
            )

            val completed = task.copy(status = TaskStatus.COMPLETED)
            assertTrue(coordinator.saveForTask(completed, now, ZoneId.of("UTC")))
            assertTrue(scheduler.scheduled.isEmpty())
            assertTrue(alertRepository.getPending().isEmpty())
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun deadlineAlertsRespectGlobalSettingExactAlarmAccessAndPastDeadlines() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "deadline-alert-settings-${UUID.randomUUID()}.db"
        val database = createDatabase(context, databaseName)
        val taskRepository = TaskRepository(database.taskDao())
        val alertRepository = DeadlineAlertRepository(database.deadlineAlertDao())
        val scheduler = FakeDeadlineAlertScheduler()
        val settings = DeadlineAlertSettings(context).apply { setEnabled(true) }
        val coordinator = DeadlineAlertCoordinator(alertRepository, scheduler, settings)
        val now = Instant.parse("2027-01-01T10:00:00Z").toEpochMilli()
        val task = TaskItem(
            id = "deadline-settings-task",
            title = "Review",
            deadline = LocalDate.of(2027, 1, 5),
            deadlineAlertPreference = DeadlineAlertPreference.ON_DEADLINE_DATE
        )

        try {
            taskRepository.insertTask(task)
            assertTrue(coordinator.saveForTask(task, now, ZoneId.of("UTC")))
            assertEquals(1, alertRepository.getPending().size)

            assertTrue(coordinator.setGloballyEnabled(false, listOf(task)))
            assertTrue(scheduler.scheduled.isEmpty())
            assertTrue(alertRepository.getPending().isEmpty())

            scheduler.exactAlarmAccess = false
            assertFalse(coordinator.setGloballyEnabled(true, listOf(task)))
            assertTrue(alertRepository.getPending().single().isActive)
            assertTrue(scheduler.scheduled.isEmpty())

            scheduler.exactAlarmAccess = true
            val noPreference = task.copy(
                deadlineAlertPreference = DeadlineAlertPreference.NONE
            )
            assertTrue(coordinator.saveForTask(noPreference, now, ZoneId.of("UTC")))
            assertTrue(alertRepository.getPending().isEmpty())

            val pastDeadline = task.copy(deadline = LocalDate.of(2026, 12, 31))
            assertTrue(coordinator.saveForTask(pastDeadline, now, ZoneId.of("UTC")))
            assertTrue(alertRepository.getForTask(task.id).isEmpty())

            val withoutDeadline = task.copy(deadline = null)
            assertTrue(coordinator.saveForTask(withoutDeadline, now, ZoneId.of("UTC")))
            assertTrue(alertRepository.getForTask(task.id).isEmpty())

            val scheduledTask = task.copy(deadline = LocalDate.of(2027, 1, 5))
            assertTrue(coordinator.saveForTask(scheduledTask, now, ZoneId.of("UTC")))
            coordinator.cancelForTask(task.id)
            taskRepository.deleteTask(task.id)
            assertTrue(alertRepository.getForTask(task.id).isEmpty())
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun firedDeadlineAlertPostsNotificationAndIsMarkedOnce() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val database = DayloopDatabase.getInstance(context)
        val scheduler = ReminderScheduler(context)
        val settings = DeadlineAlertSettings(context)
        val wasEnabled = settings.isEnabled()
        val task = TaskItem(
            id = "deadline-notification-${UUID.randomUUID()}",
            title = "Review project",
            deadline = LocalDate.now(),
            deadlineAlertPreference = DeadlineAlertPreference.ON_DEADLINE_DATE
        )
        val alertId = DeadlineAlertCoordinator.alertId(task.id, DeadlineAlertType.DEADLINE_DATE)
        val notificationId =
            DayloopNotificationManager.notificationIdForDeadlineAlert(alertId)
        val notificationManager = checkNotNull(context.getSystemService(NotificationManager::class.java))

        instrumentation.uiAutomation.grantRuntimePermission(
            context.packageName,
            Manifest.permission.POST_NOTIFICATIONS
        )
        val exactAlarmGrant = instrumentation.uiAutomation.executeShellCommand(
            "appops set ${context.packageName} SCHEDULE_EXACT_ALARM allow"
        )
        exactAlarmGrant.use { descriptor ->
            java.io.FileInputStream(descriptor.fileDescriptor).use { it.readBytes() }
        }
        assertEquals(
            NotificationPermissionStatus.ENABLED,
            NotificationPermissionManager.status(context)
        )
        assumeTrue("Exact-alarm access is required for this emulator firing test.", scheduler.canScheduleExactAlarms())
        try {
            settings.setEnabled(true)
            DayloopNotificationChannels.ensureCreated(context)
            TaskRepository(database.taskDao()).insertTask(task)
            val alert = DeadlineAlertEntity(
                id = alertId,
                taskId = task.id,
                scheduledAtEpochMillis = System.currentTimeMillis() + 5_000,
                type = DeadlineAlertType.DEADLINE_DATE.name,
                isActive = true
            )
            database.deadlineAlertDao().insert(alert)
            assertEquals(
                ReminderScheduleResult.SCHEDULED,
                scheduler.scheduleDeadlineAlert(alert, System.currentTimeMillis())
            )

            val timeoutAt = SystemClock.elapsedRealtime() + 12_000
            var notificationPosted = false
            while (SystemClock.elapsedRealtime() < timeoutAt && !notificationPosted) {
                notificationPosted = notificationManager.activeNotifications
                    .any { it.id == notificationId }
                if (!notificationPosted) SystemClock.sleep(50)
            }

            assertTrue(notificationPosted)
            val firedAlert = database.deadlineAlertDao().getById(alertId)
            assertFalse(firedAlert?.isActive ?: true)
            assertTrue(firedAlert?.isFired == true)
        } finally {
            notificationManager.cancel(notificationId)
            database.taskDao().deleteTaskById(task.id)
            settings.setEnabled(wasEnabled)
        }
    }

    private fun createDatabase(context: Context, name: String): DayloopDatabase =
        Room.databaseBuilder<DayloopDatabase>(context.applicationContext, name)
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()

    private fun createVersionOneDatabase(context: Context, name: String, taskId: String) {
        val database = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)
        database.execSQL(
            "CREATE TABLE tasks (id TEXT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, " +
                "category TEXT NOT NULL, durationMinutes INTEGER NOT NULL, priority TEXT NOT NULL, " +
                "status TEXT NOT NULL, plannedDateEpochDay INTEGER, deadlineEpochDay INTEGER, " +
                "energy TEXT NOT NULL, flexibility TEXT NOT NULL, subtasksJson TEXT NOT NULL, " +
                "completedAtEpochMillis INTEGER, actualDurationMinutes INTEGER, PRIMARY KEY(id))"
        )
        database.execSQL(
            "CREATE TABLE task_activities (id TEXT NOT NULL, taskId TEXT NOT NULL, taskTitle TEXT NOT NULL, " +
                "type TEXT NOT NULL, occurredAtEpochMillis INTEGER NOT NULL, fromStatus TEXT, toStatus TEXT, " +
                "previousPlannedDateEpochDay INTEGER, plannedDateEpochDay INTEGER, " +
                "estimatedDurationMinutes INTEGER NOT NULL, actualDurationMinutes INTEGER, PRIMARY KEY(id))"
        )
        database.execSQL(
            "CREATE TABLE database_metadata (id INTEGER NOT NULL, sampleTasksSeeded INTEGER NOT NULL, PRIMARY KEY(id))"
        )
        database.execSQL("CREATE INDEX index_tasks_status ON tasks(status)")
        database.execSQL("CREATE INDEX index_tasks_plannedDateEpochDay ON tasks(plannedDateEpochDay)")
        database.execSQL("CREATE INDEX index_tasks_deadlineEpochDay ON tasks(deadlineEpochDay)")
        database.execSQL("CREATE INDEX index_task_activities_taskId_occurredAtEpochMillis ON task_activities(taskId, occurredAtEpochMillis)")
        database.execSQL("CREATE INDEX index_task_activities_type_occurredAtEpochMillis ON task_activities(type, occurredAtEpochMillis)")
        database.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
        database.execSQL(
            "INSERT INTO room_master_table (id, identity_hash) VALUES(42, '80ae38844c2cdfc2194c30eb508d336b')"
        )
        database.execSQL(
            "INSERT INTO tasks (id, title, description, category, durationMinutes, priority, status, " +
                "plannedDateEpochDay, deadlineEpochDay, energy, flexibility, subtasksJson, " +
                "completedAtEpochMillis, actualDurationMinutes) " +
                "VALUES (?, 'Existing task', '', 'Work', 30, 'MEDIUM', 'TODO', NULL, NULL, " +
                "'MEDIUM', 'FLEXIBLE', '[]', NULL, NULL)",
            arrayOf(taskId)
        )
        database.version = 1
        database.close()
    }

    private class FakeReminderScheduler : ReminderAlarmScheduler {
        var exactAlarmAccess = true
        var scheduleCalls = 0
        val scheduled = mutableMapOf<String, Long>()
        val cancelled = mutableSetOf<String>()

        override fun canScheduleExactAlarms(): Boolean = exactAlarmAccess

        override fun schedule(
            reminder: TaskReminderEntity,
            nowEpochMillis: Long
        ): ReminderScheduleResult {
            scheduleCalls += 1
            if (!exactAlarmAccess) return ReminderScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED
            if (reminder.scheduledAtEpochMillis <= nowEpochMillis) {
                return ReminderScheduleResult.TIME_NOT_IN_FUTURE
            }
            scheduled[reminder.id] = reminder.scheduledAtEpochMillis
            return ReminderScheduleResult.SCHEDULED
        }

        override fun cancel(reminderId: String) {
            cancelled += reminderId
            scheduled.remove(reminderId)
        }
    }

    private class FakeDeadlineAlertScheduler : DeadlineAlertAlarmScheduler {
        var exactAlarmAccess = true
        val scheduled = mutableMapOf<String, Long>()
        val cancelled = mutableSetOf<String>()

        override fun scheduleDeadlineAlert(
            alert: DeadlineAlertEntity,
            nowEpochMillis: Long
        ): ReminderScheduleResult {
            if (!exactAlarmAccess) return ReminderScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED
            if (alert.scheduledAtEpochMillis <= nowEpochMillis) {
                return ReminderScheduleResult.TIME_NOT_IN_FUTURE
            }
            scheduled[alert.id] = alert.scheduledAtEpochMillis
            return ReminderScheduleResult.SCHEDULED
        }

        override fun cancelDeadlineAlert(alertId: String) {
            cancelled += alertId
            scheduled.remove(alertId)
        }
    }
}
