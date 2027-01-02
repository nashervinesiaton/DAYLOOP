package com.nash.dayloop.data

import android.content.Context
import android.util.Log
import com.nash.dayloop.data.local.DayloopDatabase
import com.nash.dayloop.data.local.toEntity
import com.nash.dayloop.data.reminders.ReminderScheduleResult
import com.nash.dayloop.data.reminders.ReminderScheduler
import com.nash.dayloop.data.settings.NotificationPreferences
import com.nash.dayloop.ui.model.TaskStatus
import java.time.LocalDate
import java.time.ZoneId
import java.time.Instant

data class DemoDataResult(
    val taskCount: Int,
    val completedCount: Int,
    val overdueCount: Int,
    val postponedCount: Int,
    val activityCount: Int,
    val focusMinutes: Int,
    val reminderCount: Int,
    val scheduledReminderCount: Int
)

data class DemoDataClearResult(
    val taskCount: Int,
    val activityCount: Int,
    val reminderCount: Int
)

class DemoDataGenerator(context: Context) {
    private val database = DayloopDatabase.getInstance(context.applicationContext)
    private val scheduler = ReminderScheduler(context.applicationContext)
    private val notificationPreferences = NotificationPreferences(context.applicationContext)

    suspend fun generate(
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DemoDataResult {
        cancelExistingDemoAlarms()
        val dataset = DemoDatasetFactory.create(today, zoneId, Instant.now())
        database.taskDao().replaceDemoRecords(
            demoTaskIds = DemoDatasetFactory.allTaskIds(),
            demoActivityIds = DemoDatasetFactory.allActivityIds(),
            tasks = dataset.tasks.map { it.toEntity() },
            activities = dataset.activities
        )
        database.taskReminderDao().upsertAll(dataset.reminders)

        var scheduledReminderCount = 0
        if (notificationPreferences.areTaskRemindersEnabled()) {
            dataset.reminders.forEach { reminder ->
                when (scheduler.schedule(reminder)) {
                    ReminderScheduleResult.SCHEDULED -> scheduledReminderCount++
                    ReminderScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED ->
                        Log.w(TAG, "Exact-alarm access is unavailable for demo reminder ${reminder.id}.")
                    ReminderScheduleResult.TIME_NOT_IN_FUTURE ->
                        Log.w(TAG, "Demo reminder ${reminder.id} is no longer in the future.")
                }
            }
        }

        val completedTasks = dataset.tasks.filter { it.status == TaskStatus.COMPLETED }
        val overdueCount = dataset.tasks.count { task ->
            task.status != TaskStatus.COMPLETED &&
                task.deadline?.isBefore(today) == true
        }
        return DemoDataResult(
            taskCount = dataset.tasks.size,
            completedCount = completedTasks.size,
            overdueCount = overdueCount,
            postponedCount = dataset.activities.count { it.type == POSTPONED },
            activityCount = dataset.activities.size,
            focusMinutes = completedTasks.sumOf { it.actualDurationMinutes ?: 0 },
            reminderCount = dataset.reminders.size,
            scheduledReminderCount = scheduledReminderCount
        )
    }

    suspend fun clear(): DemoDataClearResult {
        val taskIds = DemoDatasetFactory.allTaskIds()
        val activityIds = DemoDatasetFactory.allActivityIds()
        val reminderIds = DemoDatasetFactory.allReminderIds().toSet()
        val taskDao = database.taskDao()
        val reminderDao = database.taskReminderDao()
        val taskCount = taskDao.countTasksByIds(taskIds)
        val activityCount = taskDao.countActivitiesByIds(activityIds)
        val reminders = reminderDao.getForTasks(taskIds)
        reminders.filter { it.id in reminderIds && it.isActive }.forEach {
            scheduler.cancel(it.id)
        }
        taskDao.clearDemoRecords(taskIds, activityIds)
        return DemoDataClearResult(
            taskCount = taskCount,
            activityCount = activityCount,
            reminderCount = reminders.count { it.id in reminderIds }
        )
    }

    private suspend fun cancelExistingDemoAlarms() {
        val demoReminderIds = DemoDatasetFactory.allReminderIds().toSet()
        database.taskReminderDao().getActive()
            .filter { it.id in demoReminderIds }
            .forEach { scheduler.cancel(it.id) }
    }

    private companion object {
        const val POSTPONED = "POSTPONED"
        const val TAG = "DayloopDemoData"
    }
}
