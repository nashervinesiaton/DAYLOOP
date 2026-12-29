package com.nash.dayloop.data.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.nash.dayloop.data.local.DayloopDatabase
import com.nash.dayloop.data.local.toTaskItem
import com.nash.dayloop.data.DeadlineAlertRepository
import com.nash.dayloop.data.deadlines.DeadlineAlertCoordinator
import com.nash.dayloop.data.deadlines.DeadlineAlertSettings
import com.nash.dayloop.data.deadlines.DeadlineAlertType
import com.nash.dayloop.data.settings.DateDisplayFormat
import com.nash.dayloop.data.settings.DayloopPreferencesStore
import com.nash.dayloop.data.settings.NotificationPreferences
import com.nash.dayloop.notifications.DayloopNotificationManager
import com.nash.dayloop.ui.model.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.ZoneId

class TaskReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ReminderScheduler.ACTION_FIRE_REMINDER -> fireReminder(context, intent)
            ReminderScheduler.ACTION_FIRE_DEADLINE_ALERT -> fireDeadlineAlert(context, intent)
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            ReminderScheduler.ACTION_RESTORE_REMINDERS -> restoreReminders(context)
        }
    }

    private fun fireReminder(context: Context, intent: Intent) {
        val reminderId = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_ID) ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = DayloopDatabase.getInstance(context)
                val reminderDao = database.taskReminderDao()
                val reminder = reminderDao.getById(reminderId) ?: return@launch
                if (!reminder.isActive) return@launch
                if (!NotificationPreferences(context).areTaskRemindersEnabled()) {
                    ReminderScheduler(context).cancel(reminder.id)
                    return@launch
                }
                val task = database.taskDao().getTaskById(reminder.taskId)
                if (task == null || task.status == TaskStatus.COMPLETED.name) {
                    reminderDao.getForTask(reminder.taskId).forEach { pending ->
                        ReminderScheduler(context).cancel(pending.id)
                    }
                    reminderDao.deactivateForTask(reminder.taskId)
                    return@launch
                }
                if (reminder.scheduledAtEpochMillis > System.currentTimeMillis()) {
                    val result = ReminderScheduler(context).schedule(reminder)
                    if (result != ReminderScheduleResult.SCHEDULED) {
                        Log.w(TAG, "Unable to restore reminder $reminderId: $result")
                    }
                    return@launch
                }
                reminderDao.setActive(reminder.id, false)
                val result = DayloopNotificationManager(context).showTaskReminder(task.toTaskItem())
                if (result != com.nash.dayloop.notifications.NotificationPostResult.POSTED) {
                    Log.w(TAG, "Notification for reminder $reminderId was not posted: $result")
                }
            } catch (exception: Exception) {
                Log.e(TAG, "Unable to deliver task reminder $reminderId", exception)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun restoreReminders(context: Context) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = DayloopDatabase.getInstance(context)
                val taskDao = database.taskDao()
                val scheduler = ReminderScheduler(context)
                val reminderRepository = com.nash.dayloop.data.TaskReminderRepository(database.taskReminderDao())
                val notificationPreferences = NotificationPreferences(context)
                TaskReminderCoordinator(
                    reminderRepository,
                    scheduler,
                    notificationPreferences::areTaskRemindersEnabled
                ).restorePending(
                    taskLookup = { taskId -> taskDao.getTaskById(taskId)?.toTaskItem() },
                    zoneId = ZoneId.systemDefault()
                )
                val alertRepository = DeadlineAlertRepository(database.deadlineAlertDao())
                val alertCoordinator = DeadlineAlertCoordinator(
                    alertRepository,
                    scheduler,
                    DeadlineAlertSettings(context)
                )
                alertCoordinator.restorePending(
                    tasks = taskDao.getAllTasks().map { it.toTaskItem() },
                    zoneId = ZoneId.systemDefault()
                )
            } catch (exception: Exception) {
                Log.e(TAG, "Unable to restore pending reminders and deadline alerts", exception)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun fireDeadlineAlert(context: Context, intent: Intent) {
        val alertId = intent.getStringExtra(ReminderScheduler.EXTRA_DEADLINE_ALERT_ID) ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (!DeadlineAlertSettings(context).isEnabled()) return@launch
                val database = DayloopDatabase.getInstance(context)
                val repository = DeadlineAlertRepository(database.deadlineAlertDao())
                val scheduler = ReminderScheduler(context)
                val alert = repository.getById(alertId) ?: return@launch
                if (!alert.isActive || alert.isFired) return@launch

                val taskEntity = database.taskDao().getTaskById(alert.taskId)
                if (taskEntity == null || taskEntity.status == TaskStatus.COMPLETED.name) {
                    scheduler.cancelDeadlineAlert(alertId)
                    repository.deactivateForTask(alert.taskId)
                    return@launch
                }
                if (alert.scheduledAtEpochMillis > System.currentTimeMillis()) {
                    val result = scheduler.scheduleDeadlineAlert(alert)
                    if (result != ReminderScheduleResult.SCHEDULED) {
                        Log.w(TAG, "Unable to restore deadline alert $alertId: $result")
                    }
                    return@launch
                }

                val task = taskEntity.toTaskItem()
                val deadline = task.deadline ?: run {
                    scheduler.cancelDeadlineAlert(alertId)
                    repository.deactivateForTask(alert.taskId)
                    return@launch
                }
                val today = java.time.LocalDate.now(ZoneId.systemDefault())
                if (deadline.isBefore(today)) {
                    repository.markFired(alertId)
                    return@launch
                }
                val coordinator = DeadlineAlertCoordinator(
                    repository,
                    scheduler,
                    DeadlineAlertSettings(context)
                )
                val fired = coordinator.markFired(alertId) ?: return@launch
                val type = if (deadline == today) {
                    DeadlineAlertType.DEADLINE_DATE
                } else {
                    DeadlineAlertType.valueOf(fired.type)
                }
                val dateDisplayFormat = try {
                    DayloopPreferencesStore(context).preferences.first().dateFormat
                } catch (exception: IOException) {
                    Log.e(TAG, "Unable to read date format preference for deadline alert.", exception)
                    DateDisplayFormat.DAY_MONTH_YEAR
                }
                val result = DayloopNotificationManager(
                    context,
                    dateDisplayFormat = dateDisplayFormat
                ).showDeadlineAlert(task, fired.id, type)
                if (result != com.nash.dayloop.notifications.NotificationPostResult.POSTED) {
                    Log.w(TAG, "Notification for deadline alert $alertId was not posted: $result")
                }
            } catch (exception: Exception) {
                Log.e(TAG, "Unable to deliver deadline alert $alertId", exception)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "DayloopReminder"
    }
}
