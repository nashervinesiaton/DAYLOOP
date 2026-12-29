package com.nash.dayloop.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nash.dayloop.R
import com.nash.dayloop.data.reminders.ReminderScheduler
import com.nash.dayloop.data.settings.AppThemeMode
import com.nash.dayloop.data.settings.DateDisplayFormat
import com.nash.dayloop.data.settings.DayloopUserPreferences
import com.nash.dayloop.notifications.DayloopNotificationChannels
import com.nash.dayloop.notifications.NotificationPermissionManager
import com.nash.dayloop.data.settings.TimeDisplayFormat
import com.nash.dayloop.data.settings.WeekStart
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.notifications.NotificationPermissionSection
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion

private enum class SettingsSubscreen {
    ROOT,
    PREFERENCES,
    ABOUT
}

@Composable
fun SettingsScreen(
    themeMode: AppThemeMode,
    themePreferenceError: Boolean,
    onThemeModeChange: (AppThemeMode) -> Unit,
    userPreferences: DayloopUserPreferences,
    userPreferencesError: Boolean,
    onWeekStartChange: (WeekStart) -> Unit,
    onTimeFormatChange: (TimeDisplayFormat) -> Unit,
    onDateFormatChange: (DateDisplayFormat) -> Unit,
    onDefaultTaskDurationChange: (Int) -> Unit,
    onSavePreferences: suspend (DayloopUserPreferences) -> Result<Unit> = { updated ->
        onWeekStartChange(updated.weekStart)
        onTimeFormatChange(updated.timeFormat)
        onDateFormatChange(updated.dateFormat)
        onDefaultTaskDurationChange(updated.defaultTaskDurationMinutes)
        Result.success(Unit)
    },
    onPreferencesDirtyChange: (Boolean) -> Unit = {},
    pendingExitAction: (() -> Unit)? = null,
    onCancelPendingExit: () -> Unit = {},
    deadlineAlertsEnabled: Boolean,
    taskRemindersEnabled: Boolean,
    notificationPreferenceError: Boolean,
    reminderExactAlarmPermissionError: Boolean,
    deadlineExactAlarmPermissionError: Boolean,
    onTaskRemindersEnabledChange: (Boolean) -> Unit,
    onDeadlineAlertsEnabledChange: (Boolean) -> Unit,
    onBackHome: () -> Unit,
    topPadding: Dp,
    bottomClearance: Dp,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val context = LocalContext.current
    var subscreenName by rememberSaveable { mutableStateOf(SettingsSubscreen.ROOT.name) }
    val subscreen = remember(subscreenName) {
        runCatching { SettingsSubscreen.valueOf(subscreenName) }.getOrDefault(SettingsSubscreen.ROOT)
    }

    LaunchedEffect(subscreen) {
        if (subscreen != SettingsSubscreen.PREFERENCES) {
            onPreferencesDirtyChange(false)
        }
    }

    var notificationsAvailable by remember(context) {
        mutableStateOf(
            NotificationPermissionManager.status(context) ==
                com.nash.dayloop.notifications.NotificationPermissionStatus.ENABLED
        )
    }
    var taskChannelEnabled by remember(context) {
        mutableStateOf(
            NotificationPermissionManager.isChannelEnabled(
                context,
                DayloopNotificationChannels.TASK_REMINDERS_ID
            )
        )
    }
    var deadlineChannelEnabled by remember(context) {
        mutableStateOf(
            NotificationPermissionManager.isChannelEnabled(
                context,
                DayloopNotificationChannels.DEADLINE_ALERTS_ID
            )
        )
    }

    AnimatedContent(
        targetState = subscreen,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(DayloopMotion.fastSpec(true)) togetherWith
                    fadeOut(DayloopMotion.fastSpec(true))
            } else if (targetState != SettingsSubscreen.ROOT) {
                (fadeIn(DayloopMotion.spec(DayloopMotion.MediumDuration)) +
                    slideInHorizontally(DayloopMotion.spec(DayloopMotion.MediumDuration)) { it / 14 }) togetherWith
                    (fadeOut(DayloopMotion.fastSpec()) +
                        slideOutHorizontally(DayloopMotion.fastSpec()) { -it / 16 })
            } else {
                (fadeIn(DayloopMotion.spec(DayloopMotion.MediumDuration)) +
                    slideInHorizontally(DayloopMotion.spec(DayloopMotion.MediumDuration)) { -it / 14 }) togetherWith
                    (fadeOut(DayloopMotion.fastSpec()) +
                        slideOutHorizontally(DayloopMotion.fastSpec()) { it / 16 })
            }
        },
        modifier = modifier.fillMaxSize(),
        label = "settings_subscreen_transition"
    ) { destination ->
        when (destination) {
            SettingsSubscreen.PREFERENCES -> {
                PreferencesScreen(
                    preferences = userPreferences,
                    preferenceError = userPreferencesError,
                    onSavePreferences = onSavePreferences,
                    onBack = {
                        onPreferencesDirtyChange(false)
                        subscreenName = SettingsSubscreen.ROOT.name
                    },
                    onDirtyStateChange = onPreferencesDirtyChange,
                    pendingExitAction = pendingExitAction,
                    onCancelPendingExit = onCancelPendingExit,
                    topPadding = topPadding,
                    bottomClearance = bottomClearance
                )
            }

            SettingsSubscreen.ABOUT -> {
                AboutScreen(
                    onBack = { subscreenName = SettingsSubscreen.ROOT.name },
                    topPadding = topPadding,
                    bottomClearance = bottomClearance
                )
            }

            SettingsSubscreen.ROOT -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = topPadding + 14.dp)
                    .padding(bottom = bottomClearance)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = colors.textPrimary
            )
            Text(
                text = stringResource(R.string.settings_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(R.string.settings_appearance),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.settings_appearance_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surfacePrimary,
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppThemeMode.entries.forEach { option ->
                        ThemeModeOption(
                            mode = option,
                            selected = themeMode == option,
                            reducedMotion = reducedMotion,
                            onSelect = onThemeModeChange
                        )
                    }
                }
            }

            if (themePreferenceError) {
                Text(
                    text = stringResource(R.string.settings_theme_storage_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.priorityUrgentContent
                )
            }
        }

        PreferencesNavigationRow(
            preferences = userPreferences,
            preferenceError = userPreferencesError,
            onClick = { subscreenName = SettingsSubscreen.PREFERENCES.name }
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(R.string.settings_notifications),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.settings_notifications_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            NotificationPermissionSection(
                onAvailabilityChanged = { notificationsAvailable = it },
                onChannelAvailabilityChanged = { reminders, deadlines ->
                    taskChannelEnabled = reminders
                    deadlineChannelEnabled = deadlines
                }
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surfacePrimary,
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column {
                    TaskReminderSettings(
                        enabled = taskRemindersEnabled,
                        controlsEnabled = notificationsAvailable,
                        channelEnabled = taskChannelEnabled,
                        exactAlarmPermissionError = reminderExactAlarmPermissionError,
                        onEnabledChange = onTaskRemindersEnabledChange
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colors.divider
                    )
                    DeadlineAlertSettings(
                        enabled = deadlineAlertsEnabled,
                        controlsEnabled = notificationsAvailable,
                        channelEnabled = deadlineChannelEnabled,
                        exactAlarmPermissionError = deadlineExactAlarmPermissionError,
                        onEnabledChange = onDeadlineAlertsEnabledChange
                    )
                }
            }
            if (notificationPreferenceError) {
                Text(
                    text = stringResource(R.string.settings_notifications_storage_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.priorityUrgentContent
                )
            }
        }

        AboutNavigationRow(
            onClick = { subscreenName = SettingsSubscreen.ABOUT.name }
        )
            }
        }
        }
    }
}

@Composable
private fun ThemeModeOption(
    mode: AppThemeMode,
    selected: Boolean,
    reducedMotion: Boolean,
    onSelect: (AppThemeMode) -> Unit
) {
    val colors = DayloopTheme.colors
    val background by animateColorAsState(
        targetValue = if (selected) colors.surfaceTinted else colors.surfacePrimary,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "theme_option_background"
    )
    val iconBackground by animateColorAsState(
        targetValue = if (selected) colors.brandPrimary.copy(alpha = 0.14f) else colors.surfaceSecondary,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "theme_option_icon_background"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) colors.brandPrimaryText else colors.textSecondary,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "theme_option_icon_tint"
    )
    val (label, description, icon) = when (mode) {
        AppThemeMode.LIGHT -> Triple(
            stringResource(R.string.settings_theme_light),
            stringResource(R.string.settings_theme_light_description),
            DayloopIcons.Sun
        )
        AppThemeMode.DARK -> Triple(
            stringResource(R.string.settings_theme_dark),
            stringResource(R.string.settings_theme_dark_description),
            DayloopIcons.Moon
        )
        AppThemeMode.SYSTEM -> Triple(
            stringResource(R.string.settings_theme_system),
            stringResource(R.string.settings_theme_system_description),
            DayloopIcons.Monitor
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.RadioButton) { onSelect(mode) }
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(14.dp),
        color = background,
        border = if (selected) {
            BorderStroke(1.dp, colors.brandPrimary.copy(alpha = 0.25f))
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = iconBackground
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = colors.textPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = colors.brandPrimary,
                    unselectedColor = colors.textTertiary
                )
            )
        }
    }
}

@Composable
private fun PreferencesNavigationRow(
    preferences: DayloopUserPreferences,
    preferenceError: Boolean,
    onClick: () -> Unit
) {
    val colors = DayloopTheme.colors
    val weekStartShort = when (preferences.weekStart) {
        WeekStart.MONDAY -> stringResource(R.string.settings_week_start_monday_short)
        WeekStart.SUNDAY -> stringResource(R.string.settings_week_start_sunday_short)
    }
    val timeLabel = when (preferences.timeFormat) {
        TimeDisplayFormat.TWELVE_HOUR -> stringResource(R.string.settings_time_format_12_hour)
        TimeDisplayFormat.TWENTY_FOUR_HOUR -> stringResource(R.string.settings_time_format_24_hour)
    }
    val summary = stringResource(
        R.string.settings_preferences_summary,
        weekStartShort,
        timeLabel,
        preferences.defaultTaskDurationMinutes
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsNavigationRow(
            title = stringResource(R.string.settings_preferences),
            subtitle = summary,
            onClick = onClick
        )
        if (preferenceError) {
            Text(
                text = stringResource(R.string.settings_preferences_storage_error),
                style = MaterialTheme.typography.bodySmall,
                color = colors.priorityUrgentContent
            )
        }
    }
}

@Composable
private fun AboutNavigationRow(onClick: () -> Unit) {
    val context = LocalContext.current
    val appInfo = remember(context) { readDayloopAppInfo(context) }
    val summary = if (appInfo.versionName.isNotBlank()) {
        stringResource(R.string.settings_about_summary, appInfo.versionName)
    } else {
        stringResource(R.string.settings_about_summary_fallback)
    }

    SettingsNavigationRow(
        title = stringResource(R.string.settings_about),
        subtitle = summary,
        onClick = onClick
    )
}

@Composable
private fun SettingsNavigationRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = DayloopTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfacePrimary,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = DayloopIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DeadlineAlertSettings(
    enabled: Boolean,
    controlsEnabled: Boolean,
    channelEnabled: Boolean,
    exactAlarmPermissionError: Boolean,
    onEnabledChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val colors = DayloopTheme.colors
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_deadline_alerts),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.settings_deadline_alerts_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            DayloopSwitch(
                checked = enabled,
                enabled = controlsEnabled,
                onCheckedChange = onEnabledChange
            )
        }
        Text(
            text = stringResource(R.string.settings_deadline_alerts_time),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
        if (!channelEnabled) {
            ChannelDisabledMessage(DayloopNotificationChannels.DEADLINE_ALERTS_ID)
        }
        if (exactAlarmPermissionError) {
            Text(
                text = stringResource(R.string.settings_exact_alarm_error),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            TextButton(
                onClick = {
                    context.startActivity(ReminderScheduler.exactAlarmSettingsIntent(context))
                }
            ) {
                Text(stringResource(R.string.settings_open_exact_alarm_settings))
            }
        }
    }
}

@Composable
private fun TaskReminderSettings(
    enabled: Boolean,
    controlsEnabled: Boolean,
    channelEnabled: Boolean,
    exactAlarmPermissionError: Boolean,
    onEnabledChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val colors = DayloopTheme.colors
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_task_reminders),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.settings_task_reminders_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            DayloopSwitch(
                checked = enabled,
                enabled = controlsEnabled,
                onCheckedChange = onEnabledChange
            )
        }
        if (!channelEnabled) {
            ChannelDisabledMessage(DayloopNotificationChannels.TASK_REMINDERS_ID)
        }
        if (exactAlarmPermissionError) {
            Text(
                text = stringResource(R.string.settings_exact_alarm_error),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            TextButton(
                onClick = {
                    context.startActivity(ReminderScheduler.exactAlarmSettingsIntent(context))
                }
            ) {
                Text(stringResource(R.string.settings_open_exact_alarm_settings))
            }
        }
    }
}

@Composable
private fun DayloopSwitch(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = DayloopTheme.colors
    Switch(
        checked = checked,
        enabled = enabled,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.surfacePrimary,
            checkedTrackColor = colors.brandPrimary,
            checkedBorderColor = colors.brandPrimary,
            uncheckedThumbColor = colors.textTertiary,
            uncheckedTrackColor = colors.surfaceSecondary,
            uncheckedBorderColor = colors.borderSubtle,
            disabledCheckedThumbColor = colors.surfacePrimary,
            disabledCheckedTrackColor = colors.brandPrimary.copy(alpha = 0.45f),
            disabledUncheckedThumbColor = colors.textTertiary,
            disabledUncheckedTrackColor = colors.surfaceSecondary
        )
    )
}

@Composable
private fun ChannelDisabledMessage(channelId: String) {
    val context = LocalContext.current
    val colors = DayloopTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(R.string.settings_notification_channel_disabled),
            style = MaterialTheme.typography.bodySmall,
            color = colors.priorityMedium
        )
        TextButton(
            onClick = {
                NotificationPermissionManager.openChannelNotificationSettings(context, channelId)
            }
        ) {
            Text(stringResource(R.string.settings_manage_channel))
        }
    }
}
