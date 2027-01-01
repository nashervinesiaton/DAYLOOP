package com.nash.dayloop.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

    if (deadlines.isEmpty()) return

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
            TextButton(onClick = onOpenPlanner) {
                Text(
                    text = "Planner",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.brandPrimaryText
                )
            }
        }

        deadlines.forEachIndexed { index, task ->
            val deadline = requireNotNull(task.deadline)
            val overdue = isDeadlineOverdue(deadline, task.isCompleted, today)
            val isDueToday = deadline == today
            val urgencyColor = when {
                overdue -> colors.priorityUrgentContent
                isDueToday -> colors.priorityHighContent
                else -> colors.textSecondary
            }
            val statusLabel = when {
                overdue -> "Overdue"
                isDueToday -> "Due today"
                else -> formatRelativeDate(deadline, today, preferences.dateFormat)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .width(82.dp)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = urgencyColor
                    )
                    Text(
                        text = DayloopDateTimeFormatter.formatDate(deadline, preferences.dateFormat),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            when {
                                overdue -> colors.priorityUrgent
                                isDueToday -> colors.priorityHigh
                                else -> colors.brandSage
                            }
                        )
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (index < deadlines.lastIndex) {
                HorizontalDivider(color = colors.divider)
            }
        }
    }
}
