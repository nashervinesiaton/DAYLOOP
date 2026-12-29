package com.nash.dayloop.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek

internal val Context.dayloopPreferences by preferencesDataStore(name = "dayloop_preferences")

enum class AppThemeMode(val preferenceValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromPreference(value: String?): AppThemeMode =
            entries.firstOrNull { it.preferenceValue == value } ?: SYSTEM
    }
}

class ThemePreferences(context: Context) {
    private val dataStore: DataStore<Preferences> =
        context.applicationContext.dayloopPreferences

    val themeMode: Flow<AppThemeMode> = dataStore.data.map { preferences ->
        AppThemeMode.fromPreference(preferences[THEME_MODE])
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { preferences ->
            preferences[THEME_MODE] = mode.preferenceValue
        }
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }
}

enum class WeekStart(val dayOfWeek: DayOfWeek, val preferenceValue: String) {
    MONDAY(DayOfWeek.MONDAY, "monday"),
    SUNDAY(DayOfWeek.SUNDAY, "sunday");

    companion object {
        fun fromPreference(value: String?): WeekStart =
            entries.firstOrNull { it.preferenceValue == value } ?: MONDAY
    }
}

enum class TimeDisplayFormat(val preferenceValue: String, val is24Hour: Boolean) {
    TWELVE_HOUR("12_hour", false),
    TWENTY_FOUR_HOUR("24_hour", true);

    companion object {
        fun fromPreference(value: String?): TimeDisplayFormat =
            entries.firstOrNull { it.preferenceValue == value } ?: TWELVE_HOUR
    }
}

enum class DateDisplayFormat(val preferenceValue: String, val pattern: String) {
    DAY_MONTH_YEAR("day_month_year", "dd/MM/yyyy"),
    MONTH_DAY_YEAR("month_day_year", "MM/dd/yyyy"),
    YEAR_MONTH_DAY("year_month_day", "yyyy-MM-dd");

    companion object {
        fun fromPreference(value: String?): DateDisplayFormat =
            entries.firstOrNull { it.preferenceValue == value } ?: DAY_MONTH_YEAR
    }
}

data class DayloopUserPreferences(
    val weekStart: WeekStart = WeekStart.MONDAY,
    val timeFormat: TimeDisplayFormat = TimeDisplayFormat.TWELVE_HOUR,
    val dateFormat: DateDisplayFormat = DateDisplayFormat.DAY_MONTH_YEAR,
    val defaultTaskDurationMinutes: Int = DEFAULT_TASK_DURATION_MINUTES
) {
    companion object {
        const val DEFAULT_TASK_DURATION_MINUTES = 30
        val TASK_DURATION_OPTIONS = listOf(15, 25, 30, 45, 60, 90)
        val DEFAULT = DayloopUserPreferences()
    }
}

class DayloopPreferencesStore(context: Context) {
    private val dataStore: DataStore<Preferences> =
        context.applicationContext.dayloopPreferences

    val preferences: Flow<DayloopUserPreferences> = dataStore.data.map { values ->
        DayloopUserPreferences(
            weekStart = WeekStart.fromPreference(values[WEEK_START]),
            timeFormat = TimeDisplayFormat.fromPreference(values[TIME_FORMAT]),
            dateFormat = DateDisplayFormat.fromPreference(values[DATE_FORMAT]),
            defaultTaskDurationMinutes = values[DEFAULT_TASK_DURATION]
                ?.takeIf { it in DayloopUserPreferences.TASK_DURATION_OPTIONS }
                ?: DayloopUserPreferences.DEFAULT_TASK_DURATION_MINUTES
        )
    }

    suspend fun setWeekStart(value: WeekStart) {
        dataStore.edit { it[WEEK_START] = value.preferenceValue }
    }

    suspend fun setTimeFormat(value: TimeDisplayFormat) {
        dataStore.edit { it[TIME_FORMAT] = value.preferenceValue }
    }

    suspend fun setDateFormat(value: DateDisplayFormat) {
        dataStore.edit { it[DATE_FORMAT] = value.preferenceValue }
    }

    suspend fun setDefaultTaskDuration(minutes: Int) {
        require(minutes in DayloopUserPreferences.TASK_DURATION_OPTIONS) {
            "Choose a supported default task duration."
        }
        dataStore.edit { it[DEFAULT_TASK_DURATION] = minutes }
    }

    suspend fun savePreferences(preferences: DayloopUserPreferences) {
        require(preferences.defaultTaskDurationMinutes in DayloopUserPreferences.TASK_DURATION_OPTIONS) {
            "Choose a supported default task duration."
        }
        dataStore.edit { values ->
            values[WEEK_START] = preferences.weekStart.preferenceValue
            values[TIME_FORMAT] = preferences.timeFormat.preferenceValue
            values[DATE_FORMAT] = preferences.dateFormat.preferenceValue
            values[DEFAULT_TASK_DURATION] = preferences.defaultTaskDurationMinutes
        }
    }

    private companion object {
        val WEEK_START = stringPreferencesKey("week_start")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val DEFAULT_TASK_DURATION = intPreferencesKey("default_task_duration_minutes")
    }
}
