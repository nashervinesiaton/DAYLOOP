package com.nash.dayloop

import android.Manifest
import android.app.NotificationManager
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nash.dayloop.notifications.DayloopNotificationChannels
import com.nash.dayloop.notifications.DayloopNotificationManager
import com.nash.dayloop.notifications.NotificationPostResult
import com.nash.dayloop.notifications.NotificationPermissionStatus
import com.nash.dayloop.ui.model.TaskItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DayloopNotificationManagerInstrumentedTest {
    @Test
    fun channelsAreCreatedOnceWithSeparateImportanceLevels() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        DayloopNotificationChannels.ensureCreated(context)
        DayloopNotificationChannels.ensureCreated(context)

        val systemManager = checkNotNull(context.getSystemService(NotificationManager::class.java))
        val taskChannel = systemManager.getNotificationChannel(
            DayloopNotificationChannels.TASK_REMINDERS_ID
        )
        val deadlineChannel = systemManager.getNotificationChannel(
            DayloopNotificationChannels.DEADLINE_ALERTS_ID
        )

        assertNotNull(taskChannel)
        assertNotNull(deadlineChannel)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, taskChannel?.importance)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, deadlineChannel?.importance)
        assertTrue(taskChannel?.description?.isNotBlank() == true)
        assertTrue(deadlineChannel?.description?.isNotBlank() == true)
    }

    @Test
    fun notificationsRespectPermissionCanOpenTheAppAndCanBeCancelled() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        instrumentation.uiAutomation.grantRuntimePermission(
            context.packageName,
            Manifest.permission.POST_NOTIFICATIONS
        )
        val systemManager = checkNotNull(context.getSystemService(NotificationManager::class.java))
        val deniedNotificationManager = DayloopNotificationManager(context) {
            NotificationPermissionStatus.DENIED
        }
        val notificationManager = DayloopNotificationManager(context) {
            NotificationPermissionStatus.ENABLED
        }
        val task = TaskItem(
            id = "notification-instrumentation-task",
            title = "Prepare the weekly review",
            description = "This private description must not appear in notifications.",
            deadline = LocalDate.of(2026, 12, 31)
        )
        val reminderId = DayloopNotificationManager.notificationIdForTask(
            task.id,
            com.nash.dayloop.notifications.TaskNotificationKind.TASK_REMINDER
        )
        val deadlineId = DayloopNotificationManager.notificationIdForTask(
            task.id,
            com.nash.dayloop.notifications.TaskNotificationKind.DEADLINE_ALERT
        )
        assertEquals(
            NotificationPostResult.PERMISSION_NOT_GRANTED,
            deniedNotificationManager.showTaskReminder(task)
        )

        try {
            assertEquals(
                NotificationPostResult.POSTED,
                notificationManager.showTaskReminder(task)
            )
            assertEquals(
                NotificationPostResult.POSTED,
                notificationManager.showDeadlineAlert(task)
            )

            val reminder = systemManager.activeNotifications
                .firstOrNull { it.id == reminderId }
                ?.notification
            assertNotNull(reminder)
            assertEquals(
                context.getString(R.string.app_name),
                reminder?.extras?.getString(android.app.Notification.EXTRA_TITLE)
            )
            assertFalse(
                reminder?.extras?.getCharSequence(android.app.Notification.EXTRA_TEXT)
                    .toString()
                    .contains("private description", ignoreCase = true)
            )
            assertEquals(
                context.getString(R.string.notification_public_content),
                reminder?.publicVersion?.extras
                    ?.getCharSequence(android.app.Notification.EXTRA_TEXT)
                    .toString()
            )

            val monitor = instrumentation.addMonitor(MainActivity::class.java.name, null, false)
            checkNotNull(reminder?.contentIntent).send()
            assertNotNull(instrumentation.waitForMonitorWithTimeout(monitor, 5_000))
            instrumentation.removeMonitor(monitor)

            notificationManager.cancel(reminderId)
            notificationManager.cancel(deadlineId)
            val cancelTimeout = SystemClock.uptimeMillis() + 2_000
            while (
                systemManager.activeNotifications.any {
                    it.id == reminderId || it.id == deadlineId
                } && SystemClock.uptimeMillis() < cancelTimeout
            ) {
                SystemClock.sleep(50)
            }
            assertFalse(systemManager.activeNotifications.any { it.id == reminderId })
            assertFalse(systemManager.activeNotifications.any { it.id == deadlineId })
        } finally {
            notificationManager.cancel(reminderId)
            notificationManager.cancel(deadlineId)
        }
    }
}
