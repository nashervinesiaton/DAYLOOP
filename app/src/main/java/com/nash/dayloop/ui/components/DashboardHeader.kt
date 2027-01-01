package com.nash.dayloop.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nash.dayloop.R
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.PineGreen
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun DashboardHeader(
    onSettingsClick: () -> Unit,
    onQuickAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    currentTime: LocalTime = remember { LocalTime.now() },
    currentDate: LocalDate = remember { LocalDate.now() }
) {
    val colors = DayloopTheme.colors
    val greeting = remember(currentTime.hour) {
        when (currentTime.hour) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val dateFormat = LocalDayloopUserPreferences.current.dateFormat
    val formattedDate = remember(currentDate, dateFormat) {
        DayloopDateTimeFormatter.formatDate(
            currentDate,
            dateFormat,
            includeWeekday = true
        )
    }
    val settingsDescription = stringResource(R.string.settings_open_accessibility)

    DayloopHeroHeader(
        title = greeting,
        subtitle = formattedDate,
        overline = "DAYLOOP",
        modifier = modifier,
        trailingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onQuickAddClick,
                    shape = CircleShape,
                    color = colors.brandPrimary,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = DayloopIcons.Plus,
                            contentDescription = "Add task",
                            tint = if (colors.isDark) PineGreen else Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Surface(
                    onClick = onSettingsClick,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .size(44.dp)
                        .semantics {
                            contentDescription = settingsDescription
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = DayloopIcons.Settings,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    )
}
