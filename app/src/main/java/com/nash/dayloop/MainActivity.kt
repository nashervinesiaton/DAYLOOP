package com.nash.dayloop

import android.graphics.Color
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.nash.dayloop.data.settings.AppThemeMode
import com.nash.dayloop.data.settings.DateDisplayFormat
import com.nash.dayloop.data.settings.DayloopPreferencesStore
import com.nash.dayloop.data.settings.DayloopUserPreferences
import com.nash.dayloop.data.settings.ThemePreferences
import com.nash.dayloop.data.settings.TimeDisplayFormat
import com.nash.dayloop.data.settings.WeekStart
import com.nash.dayloop.notifications.DayloopNotificationChannels
import com.nash.dayloop.data.reminders.ReminderScheduler
import com.nash.dayloop.ui.home.DayloopHomeScreen
import com.nash.dayloop.ui.opening.DayloopOpeningScreen
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences
import com.nash.dayloop.ui.theme.DAYLOOPTheme
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)
        DayloopNotificationChannels.ensureCreated(this)

        setContent {
            val context = LocalContext.current
            val themePreferences = remember { ThemePreferences(context.applicationContext) }
            val dayloopPreferences = remember {
                DayloopPreferencesStore(context.applicationContext)
            }
            val coroutineScope = rememberCoroutineScope()
            var themePreferenceError by remember { mutableStateOf(false) }
            var userPreferencesError by remember { mutableStateOf(false) }
            val themeMode by remember(themePreferences) {
                themePreferences.themeMode.catch { error ->
                    if (error is IOException) {
                        Log.e(THEME_PREFERENCES_TAG, "Unable to read appearance preference.", error)
                        themePreferenceError = true
                        emit(AppThemeMode.SYSTEM)
                    } else {
                        throw error
                    }
                }
            }.collectAsState(initial = AppThemeMode.SYSTEM)
            val userPreferences by remember(dayloopPreferences) {
                dayloopPreferences.preferences.catch { error ->
                    if (error is IOException) {
                        Log.e(THEME_PREFERENCES_TAG, "Unable to read DAYLOOP preferences.", error)
                        userPreferencesError = true
                        emit(DayloopUserPreferences.DEFAULT)
                    } else {
                        throw error
                    }
                }
            }.collectAsState(initial = DayloopUserPreferences.DEFAULT)
            val darkTheme = when (themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            var hasEnteredApp by rememberSaveable { mutableStateOf(false) }

            fun saveUserPreference(update: suspend () -> Unit) {
                userPreferencesError = false
                coroutineScope.launch {
                    try {
                        update()
                    } catch (error: IOException) {
                        Log.e(THEME_PREFERENCES_TAG, "Unable to save DAYLOOP preference.", error)
                        userPreferencesError = true
                    }
                }
            }

            DisposableEffect(darkTheme, hasEnteredApp) {
                val statusBarStyle = if (darkTheme && hasEnteredApp) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                val navigationBarStyle = if (!hasEnteredApp || darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = statusBarStyle,
                    navigationBarStyle = navigationBarStyle
                )
                onDispose {}
            }

            DAYLOOPTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(
                    LocalDayloopUserPreferences provides userPreferences
                ) {
                    AnimatedContent(
                    targetState = hasEnteredApp,
                    transitionSpec = {
                        if (targetState) {
                            (fadeIn(tween(360)) + slideInVertically(tween(420)) { it / 18 }) togetherWith
                                (fadeOut(tween(360)) + slideOutVertically(tween(420)) { -it })
                        } else {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                        }
                    },
                    label = "opening_to_dashboard"
                ) { entered ->
                    if (entered) {
                        DayloopHomeScreen(
                            themeMode = themeMode,
                            themePreferenceError = themePreferenceError,
                            userPreferences = userPreferences,
                            userPreferencesError = userPreferencesError,
                            onWeekStartChange = { value ->
                                saveUserPreference { dayloopPreferences.setWeekStart(value) }
                            },
                            onTimeFormatChange = { value ->
                                saveUserPreference { dayloopPreferences.setTimeFormat(value) }
                            },
                            onDateFormatChange = { value ->
                                saveUserPreference { dayloopPreferences.setDateFormat(value) }
                            },
                            onDefaultTaskDurationChange = { value ->
                                saveUserPreference {
                                    dayloopPreferences.setDefaultTaskDuration(value)
                                }
                            },
                            onSaveUserPreferences = { updated ->
                                try {
                                    dayloopPreferences.savePreferences(updated)
                                    userPreferencesError = false
                                    Result.success(Unit)
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: IOException) {
                                    Log.e(THEME_PREFERENCES_TAG, "Unable to save DAYLOOP preferences.", error)
                                    userPreferencesError = true
                                    Result.failure(error)
                                } catch (error: IllegalArgumentException) {
                                    Log.e(THEME_PREFERENCES_TAG, "Invalid DAYLOOP preferences.", error)
                                    Result.failure(error)
                                }
                            },
                            onThemeModeChange = { selectedMode ->
                                themePreferenceError = false
                                coroutineScope.launch {
                                    try {
                                        themePreferences.setThemeMode(selectedMode)
                                    } catch (error: IOException) {
                                        Log.e(
                                            THEME_PREFERENCES_TAG,
                                            "Unable to save appearance preference.",
                                            error
                                        )
                                        themePreferenceError = true
                                    }
                                }
                            }
                        )
                    } else {
                        DayloopOpeningScreen(onOpen = { hasEnteredApp = true })
                    }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        sendBroadcast(
            Intent(this, com.nash.dayloop.data.reminders.TaskReminderAlarmReceiver::class.java)
                .setAction(ReminderScheduler.ACTION_RESTORE_REMINDERS)
        )
    }

    private companion object {
        const val THEME_PREFERENCES_TAG = "DayloopTheme"
    }
}
