package com.nash.dayloop

import com.nash.dayloop.notifications.DayloopNotificationManager
import com.nash.dayloop.notifications.NotificationPermissionManager
import com.nash.dayloop.notifications.NotificationPermissionStatus
import com.nash.dayloop.notifications.TaskNotificationKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationFoundationTest {
    @Test
    fun taskNotificationIdsAreStableAndNamespacedByKind() {
        val reminderId = DayloopNotificationManager.notificationIdForTask(
            TASK_ID,
            TaskNotificationKind.TASK_REMINDER
        )

        assertEquals(
            reminderId,
            DayloopNotificationManager.notificationIdForTask(
                TASK_ID,
                TaskNotificationKind.TASK_REMINDER
            )
        )
        assertNotEquals(
            reminderId,
            DayloopNotificationManager.notificationIdForTask(
                TASK_ID,
                TaskNotificationKind.DEADLINE_ALERT
            )
        )
        assertTrue(reminderId > 0)
    }

    @Test
    fun permissionStatusDistinguishesFirstRequestDenialAndSystemSettings() {
        assertEquals(
            NotificationPermissionStatus.NOT_REQUESTED,
            NotificationPermissionManager.resolveStatus(
                apiLevel = 33,
                hasRuntimePermission = false,
                notificationsEnabled = true,
                hasRequestedPermission = false
            )
        )
        assertEquals(
            NotificationPermissionStatus.DENIED,
            NotificationPermissionManager.resolveStatus(
                apiLevel = 33,
                hasRuntimePermission = false,
                notificationsEnabled = true,
                hasRequestedPermission = true
            )
        )
        assertEquals(
            NotificationPermissionStatus.DISABLED_IN_SETTINGS,
            NotificationPermissionManager.resolveStatus(
                apiLevel = 32,
                hasRuntimePermission = true,
                notificationsEnabled = false,
                hasRequestedPermission = true
            )
        )
        assertEquals(
            NotificationPermissionStatus.ENABLED,
            NotificationPermissionManager.resolveStatus(
                apiLevel = 33,
                hasRuntimePermission = true,
                notificationsEnabled = true,
                hasRequestedPermission = false
            )
        )
    }

    private companion object {
        const val TASK_ID = "stable-notification-task"
    }
}
