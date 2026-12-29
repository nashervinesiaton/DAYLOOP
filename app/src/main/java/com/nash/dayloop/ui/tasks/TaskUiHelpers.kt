package com.nash.dayloop.ui.tasks

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.nash.dayloop.data.settings.DateDisplayFormat
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
import com.nash.dayloop.ui.model.TaskPriority
import com.nash.dayloop.ui.model.TaskStatus
import com.nash.dayloop.ui.theme.DayloopTheme
import java.time.LocalDate

@Composable
fun TaskPriority.dotColor(): Color {
    val colors = DayloopTheme.colors
    return when (this) {
        TaskPriority.URGENT -> colors.priorityUrgent
        TaskPriority.HIGH -> colors.priorityHigh
        TaskPriority.MEDIUM -> colors.priorityMedium
        TaskPriority.LOW -> colors.priorityLow
    }
}

@Composable
fun TaskPriority.textColor(): Color {
    val colors = DayloopTheme.colors
    return when (this) {
        TaskPriority.URGENT -> colors.priorityUrgentContent
        TaskPriority.HIGH -> colors.priorityHighContent
        TaskPriority.MEDIUM -> colors.priorityMediumContent
        TaskPriority.LOW -> colors.priorityLowContent
    }
}

@Composable
fun TaskPriority.containerColor(): Color {
    val colors = DayloopTheme.colors
    return when (this) {
        TaskPriority.URGENT -> colors.priorityUrgentContainer
        TaskPriority.HIGH -> colors.priorityHighContainer
        TaskPriority.MEDIUM -> colors.priorityMediumContainer
        TaskPriority.LOW -> colors.priorityLowContainer
    }
}

@Composable
fun TaskStatus.labelColor(): Color {
    val colors = DayloopTheme.colors
    return when (this) {
        TaskStatus.TODO -> colors.textSecondary
        TaskStatus.IN_PROGRESS -> colors.brandPrimaryText
        TaskStatus.COMPLETED -> colors.brandPrimaryText
    }
}

fun formatRelativeDate(
    date: LocalDate,
    today: LocalDate = LocalDate.now(),
    dateFormat: DateDisplayFormat = DateDisplayFormat.DAY_MONTH_YEAR
): String = when (date) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    today.minusDays(1) -> "Yesterday"
    else -> {
        DayloopDateTimeFormatter.formatDate(date, dateFormat)
    }
}

fun isDeadlineOverdue(
    deadline: LocalDate?,
    isCompleted: Boolean,
    today: LocalDate = LocalDate.now()
): Boolean = deadline != null && !isCompleted && deadline.isBefore(today)
