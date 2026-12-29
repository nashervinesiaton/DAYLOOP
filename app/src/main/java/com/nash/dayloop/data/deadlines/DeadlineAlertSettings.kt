package com.nash.dayloop.data.deadlines

import android.content.Context
import com.nash.dayloop.data.settings.NotificationPreferences

class DeadlineAlertSettings(context: Context) {
    private val preferences = NotificationPreferences(context)

    suspend fun isEnabled(): Boolean = preferences.areDeadlineAlertsEnabled()

    suspend fun setEnabled(enabled: Boolean) =
        preferences.setDeadlineAlertsEnabled(enabled)
}
