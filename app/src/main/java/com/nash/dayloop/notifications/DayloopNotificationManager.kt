package com.nash.dayloop.notifications

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.nash.dayloop.MainActivity
import com.nash.dayloop.R
import com.nash.dayloop.data.deadlines.DeadlineAlertType
import com.nash.dayloop.data.settings.DateDisplayFormat
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
import com.nash.dayloop.ui.model.TaskItem

enum class TaskNotificationKind(
    internal val channelId: String,
    internal val idPrefix: Int,
    internal val category: String,
    internal val legacyPriority: Int
) {
    TASK_REMINDER(
        channelId = DayloopNotificationChannels.TASK_REMINDERS_ID,
        idPrefix = 0,
        category = NotificationCompat.CATEGORY_REMINDER,
        legacyPriority = NotificationCompat.PRIORITY_DEFAULT
    ),
    DEADLINE_ALERT(
        channelId = DayloopNotificationChannels.DEADLINE_ALERTS_ID,
        idPrefix = 0x40000000,
        category = NotificationCompat.CATEGORY_ALARM,
        legacyPriority = NotificationCompat.PRIORITY_HIGH
    )
}

enum class NotificationPostResult {
    POSTED,
    PERMISSION_NOT_GRANTED,
    NOTIFICATIONS_DISABLED
}

class DayloopNotificationManager(
    context: Context,
    private val dateDisplayFormat: DateDisplayFormat = DateDisplayFormat.DAY_MONTH_YEAR,
    private val permissionStatusProvider: (() -> NotificationPermissionStatus)? = null
) {
    private val appContext = context.applicationContext
    private val notificationManager = NotificationManagerCompat.from(appContext)

    fun showTaskReminder(task: TaskItem): NotificationPostResult =
        showNotification(task, TaskNotificationKind.TASK_REMINDER)

    fun showDeadlineAlert(task: TaskItem): NotificationPostResult =
        showNotification(task, TaskNotificationKind.DEADLINE_ALERT)

    fun showDeadlineAlert(
        task: TaskItem,
        alertId: String,
        type: DeadlineAlertType
    ): NotificationPostResult {
        val deadline = task.deadline
        val title = task.title.ifBlank {
            appContext.getString(R.string.notification_untitled_task)
        }
        val content = when (type) {
            DeadlineAlertType.DAY_BEFORE ->
                appContext.getString(R.string.notification_deadline_tomorrow, title)
            DeadlineAlertType.DEADLINE_DATE ->
                appContext.getString(R.string.notification_deadline_today, title)
        }
        return showNotification(
            task = task,
            kind = TaskNotificationKind.DEADLINE_ALERT,
            notificationId = notificationIdForDeadlineAlert(alertId),
            contentOverride = if (deadline == null) content else {
                val formattedDeadline =
                    DayloopDateTimeFormatter.formatDate(deadline, dateDisplayFormat)
                "$content · $formattedDeadline"
            }
        )
    }

    fun cancel(notificationId: Int) {
        notificationManager.cancel(notificationId)
    }

    private fun showNotification(
        task: TaskItem,
        kind: TaskNotificationKind,
        notificationId: Int = notificationIdForTask(task.id, kind),
        contentOverride: String? = null
    ): NotificationPostResult {
        when (permissionStatusProvider?.invoke() ?: NotificationPermissionManager.status(appContext)) {
            NotificationPermissionStatus.NOT_REQUESTED,
            NotificationPermissionStatus.DENIED -> return NotificationPostResult.PERMISSION_NOT_GRANTED
            NotificationPermissionStatus.DISABLED_IN_SETTINGS ->
                return NotificationPostResult.NOTIFICATIONS_DISABLED
            NotificationPermissionStatus.ENABLED -> Unit
        }

        DayloopNotificationChannels.ensureCreated(appContext)
        val notification = buildNotification(task, kind, notificationId, contentOverride)

        return try {
            notificationManager.notify(notificationId, notification)
            NotificationPostResult.POSTED
        } catch (_: SecurityException) {
            NotificationPostResult.PERMISSION_NOT_GRANTED
        }
    }

    private fun buildNotification(
        task: TaskItem,
        kind: TaskNotificationKind,
        notificationId: Int,
        contentOverride: String?
    ): Notification {
        val appName = appContext.getString(R.string.app_name)
        val taskTitle = task.title.ifBlank {
            appContext.getString(R.string.notification_untitled_task)
        }
        val content = contentOverride ?: when (kind) {
            TaskNotificationKind.TASK_REMINDER ->
                appContext.getString(R.string.notification_task_reminder_body, taskTitle)
            TaskNotificationKind.DEADLINE_ALERT -> task.deadline?.let { deadline ->
                val formattedDeadline =
                    DayloopDateTimeFormatter.formatDate(deadline, dateDisplayFormat)
                appContext.getString(
                    R.string.notification_deadline_alert_body_with_date,
                    taskTitle,
                    formattedDeadline
                )
            } ?: appContext.getString(R.string.notification_deadline_alert_body, taskTitle)
        }
        val contentIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val publicVersion = NotificationCompat.Builder(appContext, kind.channelId)
            .setSmallIcon(R.drawable.ic_stat_dayloop)
            .setContentTitle(appName)
            .setContentText(appContext.getString(R.string.notification_public_content))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(kind.category)
            .build()

        return NotificationCompat.Builder(appContext, kind.channelId)
            .setSmallIcon(R.drawable.ic_stat_dayloop)
            .setColor(ContextCompat.getColor(appContext, R.color.dayloop_forest_green))
            .setContentTitle(appName)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setCategory(kind.category)
            .setPriority(kind.legacyPriority)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .build()
    }

    companion object {
        fun notificationIdForDeadlineAlert(alertId: String): Int =
            TaskNotificationKind.DEADLINE_ALERT.idPrefix +
                ("${TaskNotificationKind.DEADLINE_ALERT.name}:$alertId".hashCode() and 0x3FFFFFFF)

        fun notificationIdForTask(taskId: String, kind: TaskNotificationKind): Int {
            val taskHash = ("${kind.name}:$taskId".hashCode() and 0x3FFFFFFF).coerceAtLeast(1)
            return kind.idPrefix + taskHash
        }
    }
}
