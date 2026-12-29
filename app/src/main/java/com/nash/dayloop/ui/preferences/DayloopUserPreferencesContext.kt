package com.nash.dayloop.ui.preferences

import androidx.compose.runtime.staticCompositionLocalOf
import com.nash.dayloop.data.settings.DayloopUserPreferences

val LocalDayloopUserPreferences = staticCompositionLocalOf {
    DayloopUserPreferences.DEFAULT
}
