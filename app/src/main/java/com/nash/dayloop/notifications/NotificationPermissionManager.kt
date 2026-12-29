package com.nash.dayloop.notifications

import android.Manifest
import android.content.Context
import android.content.Intent
import android.app.NotificationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

enum class NotificationPermissionStatus {
    ENABLED,
    NOT_REQUESTED,
    DENIED,
    DISABLED_IN_SETTINGS
}

object NotificationPermissionManager {
    private const val PREFERENCES_NAME = "dayloop_notification_preferences"
    private const val REQUESTED_KEY = "post_notifications_requested"

    fun status(context: Context): NotificationPermissionStatus {
        val hasRequestedPermission = context.getSharedPreferences(
            PREFERENCES_NAME,
            Context.MODE_PRIVATE
        ).getBoolean(REQUESTED_KEY, false)
        val hasRuntimePermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        return resolveStatus(
            apiLevel = Build.VERSION.SDK_INT,
            hasRuntimePermission = hasRuntimePermission,
            notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled(),
            hasRequestedPermission = hasRequestedPermission
        )
    }

    fun markPermissionRequested(context: Context) {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(REQUESTED_KEY, true)
            .apply()
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        context.startActivity(intent)
    }

    fun isChannelEnabled(context: Context, channelId: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.getNotificationChannel(channelId)?.importance
            ?.let { it != NotificationManager.IMPORTANCE_NONE }
            ?: true
    }

    fun openChannelNotificationSettings(context: Context, channelId: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startActivity(
                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    .putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } else {
            openAppNotificationSettings(context)
        }
    }

    internal fun resolveStatus(
        apiLevel: Int,
        hasRuntimePermission: Boolean,
        notificationsEnabled: Boolean,
        hasRequestedPermission: Boolean
    ): NotificationPermissionStatus = when {
        apiLevel >= Build.VERSION_CODES.TIRAMISU && !hasRuntimePermission ->
            if (hasRequestedPermission) {
                NotificationPermissionStatus.DENIED
            } else {
                NotificationPermissionStatus.NOT_REQUESTED
            }
        notificationsEnabled -> NotificationPermissionStatus.ENABLED
        else -> NotificationPermissionStatus.DISABLED_IN_SETTINGS
    }
}
