package com.nash.dayloop.data.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.nash.dayloop.data.local.TaskReminderEntity
import com.nash.dayloop.data.local.DeadlineAlertEntity

enum class ReminderScheduleResult {
    SCHEDULED,
    EXACT_ALARM_PERMISSION_REQUIRED,
    TIME_NOT_IN_FUTURE
}

interface ReminderAlarmScheduler {
    fun canScheduleExactAlarms(): Boolean
    fun schedule(
        reminder: TaskReminderEntity,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): ReminderScheduleResult
    fun cancel(reminderId: String)
}

interface DeadlineAlertAlarmScheduler {
    fun scheduleDeadlineAlert(
        alert: DeadlineAlertEntity,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): ReminderScheduleResult

    fun cancelDeadlineAlert(alertId: String)
}

class ReminderScheduler(context: Context) : ReminderAlarmScheduler, DeadlineAlertAlarmScheduler {
    private val appContext = context.applicationContext
    private val alarmManager = checkNotNull(appContext.getSystemService(AlarmManager::class.java)) {
        "AlarmManager is unavailable."
    }

    override fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    override fun schedule(
        reminder: TaskReminderEntity,
        nowEpochMillis: Long
    ): ReminderScheduleResult {
        if (reminder.scheduledAtEpochMillis <= nowEpochMillis) {
            return ReminderScheduleResult.TIME_NOT_IN_FUTURE
        }
        if (!canScheduleExactAlarms()) {
            return ReminderScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED
        }
        return try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                reminder.scheduledAtEpochMillis,
                requireNotNull(pendingIntent(reminder.id))
            )
            ReminderScheduleResult.SCHEDULED
        } catch (_: SecurityException) {
            ReminderScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED
        }
    }

    override fun cancel(reminderId: String) {
        val alarmPendingIntent = requireNotNull(pendingIntent(reminderId))
        alarmManager.cancel(alarmPendingIntent)
        alarmPendingIntent.cancel()
    }

    override fun scheduleDeadlineAlert(
        alert: DeadlineAlertEntity,
        nowEpochMillis: Long
    ): ReminderScheduleResult {
        if (alert.scheduledAtEpochMillis <= nowEpochMillis) {
            return ReminderScheduleResult.TIME_NOT_IN_FUTURE
        }
        if (!canScheduleExactAlarms()) {
            return ReminderScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED
        }
        return try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                alert.scheduledAtEpochMillis,
                requireNotNull(deadlinePendingIntent(alert.id))
            )
            ReminderScheduleResult.SCHEDULED
        } catch (_: SecurityException) {
            ReminderScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED
        }
    }

    override fun cancelDeadlineAlert(alertId: String) {
        val alarmPendingIntent = requireNotNull(deadlinePendingIntent(alertId))
        alarmManager.cancel(alarmPendingIntent)
        alarmPendingIntent.cancel()
    }

    private fun pendingIntent(reminderId: String): PendingIntent? {
        val intent = Intent(appContext, TaskReminderAlarmReceiver::class.java)
            .setAction(ACTION_FIRE_REMINDER)
            .setData(Uri.parse("dayloop://task-reminder/$reminderId"))
            .putExtra(EXTRA_REMINDER_ID, reminderId)
        val requestCode = reminderId.hashCode() and 0x7FFFFFFF
        return PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun deadlinePendingIntent(alertId: String): PendingIntent? {
        val intent = Intent(appContext, TaskReminderAlarmReceiver::class.java)
            .setAction(ACTION_FIRE_DEADLINE_ALERT)
            .setData(Uri.parse("dayloop://deadline-alert/$alertId"))
            .putExtra(EXTRA_DEADLINE_ALERT_ID, alertId)
        val requestCode = alertId.hashCode() and 0x7FFFFFFF
        return PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_FIRE_REMINDER = "com.nash.dayloop.action.FIRE_TASK_REMINDER"
        const val EXTRA_REMINDER_ID = "com.nash.dayloop.extra.TASK_REMINDER_ID"
        const val ACTION_FIRE_DEADLINE_ALERT = "com.nash.dayloop.action.FIRE_DEADLINE_ALERT"
        const val EXTRA_DEADLINE_ALERT_ID = "com.nash.dayloop.extra.DEADLINE_ALERT_ID"
        const val ACTION_RESTORE_REMINDERS = "com.nash.dayloop.action.RESTORE_TASK_REMINDERS"

        fun exactAlarmSettingsIntent(context: Context): Intent =
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                .setData(Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
