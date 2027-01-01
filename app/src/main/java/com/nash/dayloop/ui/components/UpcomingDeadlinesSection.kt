package com.nash.dayloop.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences
import com.nash.dayloop.ui.tasks.formatRelativeDate
import com.nash.dayloop.ui.tasks.isDeadlineOverdue
import com.nash.dayloop.ui.theme.DayloopTheme
import java.time.LocalDate

@Composable
fun UpcomingDeadlinesSection(
    tasks: List<TaskItem>,
    onOpenPlanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val preferences = LocalDayloopUserPreferences.current
    val today = LocalDate.now()
    val deadlines = tasks
        .filter { !it.isCompleted && it.deadline != null }
        .sortedBy { it.deadline }
        .take(3)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Deadlines",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
            TextButton(
                onClick = onOpenPlanner,
                modifier = Modifier.height(44.dp)
            ) {
                Text(
                    text = "Planner",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.brandPrimaryText
                )
            }
        }

        if (deadlines.isEmpty()) {
            Text(
                text = "No open deadlines.",
                modifier = Modifier.padding(vertical = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        } else {
            deadlines.forEachIndexed { index, task ->
                val deadline = requireNotNull(task.deadline)
                val overdue = isDeadlineOverdue(deadline, task.isCompleted, today)
                val isDueToday = deadline == today
                val urgencyColor = when {
                    overdue -> colors.priorityUrgentContent
                    isDueToday -> colors.priorityHighContent
                    else -> colors.textSecondary
                }
                val markerColor = when {
                    overdue -> colors.priorityUrgent
                    isDueToday -> colors.priorityHigh
                    else -> colors.brandSage
                }
                val statusLabel = when {
                    overdue -> "Overdue"
                    isDueToday -> "Due today"
                    else -> formatRelativeDate(deadline, today, preferences.dateFormat)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.width(86.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = urgencyColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = DayloopDateTimeFormatter.formatDate(
                                deadline,
                                preferences.dateFormat
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .width(20.dp)
                            .height(72.dp)
                    ) {
                        val axisX = size.width / 2f
                        val centerY = size.height / 2f
                        val lineStart = if (index == 0) centerY else 0f
                        val lineEnd = if (index == deadlines.lastIndex) centerY else size.height
                        drawLine(
                            color = colors.divider,
                            start = Offset(axisX, lineStart),
                            end = Offset(axisX, lineEnd),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawCircle(
                            color = markerColor,
                            radius = 4.dp.toPx(),
                                center = Offset(axisX, centerY)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = task.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
