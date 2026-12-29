package com.nash.dayloop.data.settings

import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dayloopNotificationPreferences by preferencesDataStore(
    name = "dayloop_notification_preferences",
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, "deadline_alert_settings"))
    }
)

class NotificationPreferences(context: Context) {
    private val dataStore = context.applicationContext.dayloopNotificationPreferences

    val taskRemindersEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[TASK_REMINDERS_ENABLED] ?: true
    }

    val deadlineAlertsEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[DEADLINE_ALERTS_ENABLED] ?: true
    }

    suspend fun areTaskRemindersEnabled(): Boolean = taskRemindersEnabled.first()

    suspend fun setTaskRemindersEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[TASK_REMINDERS_ENABLED] = enabled
        }
    }

    suspend fun areDeadlineAlertsEnabled(): Boolean = deadlineAlertsEnabled.first()

    suspend fun setDeadlineAlertsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[DEADLINE_ALERTS_ENABLED] = enabled
        }
    }

    private companion object {
        val TASK_REMINDERS_ENABLED = booleanPreferencesKey("task_reminders_enabled")
        val DEADLINE_ALERTS_ENABLED = booleanPreferencesKey("enabled")
    }
}
