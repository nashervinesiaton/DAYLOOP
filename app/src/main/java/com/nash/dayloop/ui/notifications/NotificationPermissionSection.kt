package com.nash.dayloop.ui.notifications

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.nash.dayloop.R
import com.nash.dayloop.notifications.NotificationPermissionManager
import com.nash.dayloop.notifications.NotificationPermissionStatus
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion

@Composable
fun NotificationPermissionSection(
    onAvailabilityChanged: (Boolean) -> Unit,
    onChannelAvailabilityChanged: (Boolean, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    var status by remember(context) {
        mutableStateOf(NotificationPermissionManager.status(context))
    }
    var taskChannelEnabled by remember(context) {
        mutableStateOf(
            NotificationPermissionManager.isChannelEnabled(
                context,
                com.nash.dayloop.notifications.DayloopNotificationChannels.TASK_REMINDERS_ID
            )
        )
    }
    var deadlineChannelEnabled by remember(context) {
        mutableStateOf(
            NotificationPermissionManager.isChannelEnabled(
                context,
                com.nash.dayloop.notifications.DayloopNotificationChannels.DEADLINE_ALERTS_ID
            )
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        status = NotificationPermissionManager.status(context)
    }
    val lifecycleOwner = remember(context) { context.findLifecycleOwner() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                status = NotificationPermissionManager.status(context)
                taskChannelEnabled = NotificationPermissionManager.isChannelEnabled(
                    context,
                    com.nash.dayloop.notifications.DayloopNotificationChannels.TASK_REMINDERS_ID
                )
                deadlineChannelEnabled = NotificationPermissionManager.isChannelEnabled(
                    context,
                    com.nash.dayloop.notifications.DayloopNotificationChannels.DEADLINE_ALERTS_ID
                )
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }
    LaunchedEffect(status) {
        onAvailabilityChanged(status == NotificationPermissionStatus.ENABLED)
    }
    LaunchedEffect(taskChannelEnabled, deadlineChannelEnabled) {
        onChannelAvailabilityChanged(taskChannelEnabled, deadlineChannelEnabled)
    }

    val available = status == NotificationPermissionStatus.ENABLED
    val statusText = when (status) {
        NotificationPermissionStatus.ENABLED ->
            stringResource(R.string.settings_notifications_allowed)
        NotificationPermissionStatus.NOT_REQUESTED ->
            stringResource(R.string.settings_notifications_not_requested)
        NotificationPermissionStatus.DENIED ->
            stringResource(R.string.settings_notifications_denied)
        NotificationPermissionStatus.DISABLED_IN_SETTINGS ->
            stringResource(R.string.settings_notifications_disabled_in_system)
    }
    val indicatorColor by animateColorAsState(
        targetValue = if (available) colors.brandPrimary else colors.priorityMedium,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "notification_permission_indicator"
    )
    val actionLabel = when (status) {
        NotificationPermissionStatus.NOT_REQUESTED ->
            stringResource(R.string.settings_enable_notifications)
        NotificationPermissionStatus.ENABLED ->
            stringResource(R.string.settings_manage_notification_settings)
        NotificationPermissionStatus.DENIED,
        NotificationPermissionStatus.DISABLED_IN_SETTINGS ->
            stringResource(R.string.settings_open_notification_settings)
    }
    val enableNotificationsLabel = stringResource(R.string.settings_enable_notifications)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfacePrimary,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription = enableNotificationsLabel
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape,
                    color = indicatorColor.copy(alpha = 0.13f)
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = DayloopIcons.Bell,
                            contentDescription = null,
                            tint = indicatorColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_enable_notifications),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (available) colors.brandPrimaryText else colors.textSecondary
                    )
                }
                Switch(
                    checked = available,
                    onCheckedChange = {
                        if (
                            it &&
                            status == NotificationPermissionStatus.NOT_REQUESTED &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        ) {
                            NotificationPermissionManager.markPermissionRequested(context)
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            NotificationPermissionManager.openAppNotificationSettings(context)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.surfacePrimary,
                        checkedTrackColor = colors.brandPrimary,
                        checkedBorderColor = colors.brandPrimary,
                        uncheckedThumbColor = colors.textTertiary,
                        uncheckedTrackColor = colors.surfaceSecondary,
                        uncheckedBorderColor = colors.borderSubtle
                    ),
                    modifier = Modifier.semantics {
                        contentDescription = enableNotificationsLabel
                    }
                )
            }

            if (!available) {
                Text(
                    text = stringResource(R.string.settings_notifications_unavailable_explanation),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Button(
                    onClick = {
                        if (
                            status == NotificationPermissionStatus.NOT_REQUESTED &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        ) {
                            NotificationPermissionManager.markPermissionRequested(context)
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            NotificationPermissionManager.openAppNotificationSettings(context)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceTinted,
                        contentColor = colors.brandPrimaryText
                    )
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

private fun Context.findLifecycleOwner(): LifecycleOwner? = when (this) {
    is LifecycleOwner -> this
    is ContextWrapper -> baseContext.findLifecycleOwner()
    else -> null
}
