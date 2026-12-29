package com.nash.dayloop.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.nash.dayloop.R

object DayloopNotificationChannels {
    const val TASK_REMINDERS_ID = "dayloop.task_reminders"
    const val DEADLINE_ALERTS_ID = "dayloop.deadline_alerts"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val notificationManager = checkNotNull(
            context.getSystemService(NotificationManager::class.java)
        ) { "NotificationManager is unavailable." }

        val channels = listOf(
            NotificationChannel(
                TASK_REMINDERS_ID,
                context.getString(R.string.notification_channel_task_reminders_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_task_reminders_description)
            },
            NotificationChannel(
                DEADLINE_ALERTS_ID,
                context.getString(R.string.notification_channel_deadline_alerts_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_deadline_alerts_description)
            }
        )

        channels.forEach { channel ->
            if (notificationManager.getNotificationChannel(channel.id) == null) {
                notificationManager.createNotificationChannel(channel)
            }
        }
    }
}
