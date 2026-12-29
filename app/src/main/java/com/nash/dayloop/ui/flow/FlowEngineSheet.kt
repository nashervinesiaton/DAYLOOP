package com.nash.dayloop.ui.flow

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.model.FlowEnergy
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.sampleDashboardTasks
import com.nash.dayloop.ui.tasks.containerColor
import com.nash.dayloop.ui.tasks.formatRelativeDate
import com.nash.dayloop.ui.tasks.isDeadlineOverdue
import com.nash.dayloop.ui.tasks.textColor
import com.nash.dayloop.ui.theme.DAYLOOPTheme
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences
import com.nash.dayloop.ui.theme.ForestGreen
import com.nash.dayloop.ui.theme.PineGreen
import com.nash.dayloop.ui.theme.rememberReducedMotion

private val TimePresets = listOf(5, 15, 30, 45, 60)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlowEngineSheet(
    tasks: List<TaskItem>,
    initialMinutes: Int = 30,
    initialEnergy: FlowEnergy = FlowEnergy.MEDIUM,
    onStartFocusSession: (TaskItem, Int) -> Unit,
    onViewTaskDetails: (TaskItem) -> Unit,
    onAddTask: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = DayloopTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfacePrimary,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.borderSubtle)
            )
        }
    ) {
        FlowEngineContent(
            tasks = tasks,
            initialMinutes = initialMinutes,
            initialEnergy = initialEnergy,
            onStartFocusSession = onStartFocusSession,
            onViewTaskDetails = onViewTaskDetails,
            onAddTask = onAddTask,
            onDismiss = onDismiss
        )
    }
}

@Composable
internal fun FlowEngineContent(
    tasks: List<TaskItem>,
    initialMinutes: Int = 30,
    initialEnergy: FlowEnergy = FlowEnergy.MEDIUM,
    onStartFocusSession: (TaskItem, Int) -> Unit,
    onViewTaskDetails: (TaskItem) -> Unit,
    onAddTask: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val dateFormat = LocalDayloopUserPreferences.current.dateFormat

    var availableMinutes by remember { mutableIntStateOf(initialMinutes) }
    var isCustomTime by remember { mutableStateOf(initialMinutes !in TimePresets) }
    var customTimeText by remember { mutableStateOf(initialMinutes.toString()) }
    var currentEnergy by remember { mutableStateOf(initialEnergy) }

    var recommendationIndex by remember { mutableIntStateOf(0) }
    var hasRevealedResult by remember { mutableStateOf(true) }

    val pendingTasks = remember(tasks) { tasks.filterNot { it.isCompleted } }

    // Calculate ranked recommendations using FlowEngine scoring logic
    val recommendations = remember(pendingTasks, availableMinutes, currentEnergy, dateFormat) {
        FlowEngine.recommendTasks(
            pendingTasks,
            availableMinutes,
            currentEnergy,
            dateFormat = dateFormat
        )
    }

    val currentRecommendation = remember(recommendations, recommendationIndex) {
        if (recommendations.isNotEmpty()) {
            recommendations[recommendationIndex.coerceIn(0, recommendations.size - 1)]
        } else null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Header: Clean Title & Supporting Text (No Sparkle Icons)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Find Your Next Task",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary
                )
                Text(
                    text = "Tell us how much time and energy you have. We'll help you decide what to work on.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(end = 16.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceSecondary)
                    .clickable(onClick = onDismiss)
                    .semantics { contentDescription = "Close" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = DayloopIcons.Close,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        HorizontalDivider(color = colors.divider)

        if (pendingTasks.isEmpty()) {
            // Empty State: No unfinished tasks
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceSecondary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceTinted),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = DayloopIcons.Check,
                            contentDescription = null,
                            tint = colors.brandPrimaryText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "You're all caught up!",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "You don't have any unfinished tasks right now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                    Button(
                        onClick = {
                            onDismiss()
                            onAddTask()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForestGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text(
                            text = "+ Add a new task",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        } else {
            // 2. Time Selection
            FlowSection(
                question = "How much time do you have?",
                helperText = "Choose the time you can comfortably spend right now."
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TimePresets.forEach { minutes ->
                            val isSelected = !isCustomTime && availableMinutes == minutes
                            TimeChoicePill(
                                label = "$minutes min",
                                selected = isSelected,
                                reducedMotion = reducedMotion,
                                onClick = {
                                    isCustomTime = false
                                    availableMinutes = minutes
                                    recommendationIndex = 0
                                    hasRevealedResult = true
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        TimeChoicePill(
                            label = "Custom",
                            selected = isCustomTime,
                            reducedMotion = reducedMotion,
                            onClick = {
                                isCustomTime = true
                                customTimeText = availableMinutes.toString()
                                recommendationIndex = 0
                                hasRevealedResult = true
                            },
                            modifier = Modifier.weight(1.2f)
                        )
                    }

                    AnimatedVisibility(
                        visible = isCustomTime,
                        enter = fadeIn(DayloopMotion.fastSpec(reducedMotion)) + expandVertically(DayloopMotion.fastSpec(reducedMotion)),
                        exit = fadeOut(DayloopMotion.fastSpec(reducedMotion)) + shrinkVertically(DayloopMotion.fastSpec(reducedMotion))
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceSecondary
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Custom duration (minutes)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StepperButton(label = "−5") {
                                        val next = (availableMinutes - 5).coerceAtLeast(1)
                                        availableMinutes = next
                                        customTimeText = next.toString()
                                        recommendationIndex = 0
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(58.dp)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.surfacePrimary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicTextField(
                                            value = customTimeText,
                                            onValueChange = { raw ->
                                                val digits = raw.filter { it.isDigit() }.take(3)
                                                customTimeText = digits
                                                digits.toIntOrNull()?.let { parsed ->
                                                    if (parsed in 1..480) {
                                                        availableMinutes = parsed
                                                        recommendationIndex = 0
                                                    }
                                                }
                                            },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.labelLarge.copy(
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            cursorBrush = SolidColor(colors.brandPrimary),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                    }
                                    StepperButton(label = "+5") {
                                        val next = (availableMinutes + 5).coerceAtMost(480)
                                        availableMinutes = next
                                        customTimeText = next.toString()
                                        recommendationIndex = 0
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Energy Selection
            FlowSection(question = "How's your energy?") {
                EnergySelectionOptions(
                    selectedEnergy = currentEnergy,
                    reducedMotion = reducedMotion,
                    onSelectEnergy = { energy ->
                        currentEnergy = energy
                        recommendationIndex = 0
                        hasRevealedResult = true
                    }
                )
            }

            // 4. Recommendation Result Card or Trigger
            if (hasRevealedResult && currentRecommendation != null) {
                val rec = currentRecommendation
                val task = rec.task
                val isOverdue = isDeadlineOverdue(task.deadline, task.isCompleted)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceSecondary,
                    border = BorderStroke(1.dp, colors.borderSubtle.copy(alpha = 0.8f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Badge & Option Counter
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = colors.surfaceTinted
                            ) {
                                Text(
                                    text = if (rec.isExactMatch) "Recommended Task" else "Closest Alternative",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.brandPrimaryText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            if (recommendations.size > 1) {
                                Text(
                                    text = "Option ${recommendationIndex + 1} of ${recommendations.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.textSecondary
                                )
                            }
                        }

                        // Task Title
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Metadata Badges
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.surfacePrimary
                            ) {
                                Text(
                                    text = "${task.durationMinutes} min",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = task.priority.containerColor()
                            ) {
                                Text(
                                    text = "${task.priority.label} priority",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = task.priority.textColor(),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            if (task.plannedDate != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.surfacePrimary
                                ) {
                                    Text(
                                        text = "Planned ${formatRelativeDate(
                                            task.plannedDate,
                                            dateFormat = LocalDayloopUserPreferences.current.dateFormat
                                        )}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = colors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            if (task.deadline != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isOverdue) colors.priorityUrgentContainer else colors.priorityHighContainer
                                ) {
                                    Text(
                                        text = if (isOverdue) {
                                            "Overdue (${formatRelativeDate(
                                                task.deadline,
                                                dateFormat = LocalDayloopUserPreferences.current.dateFormat
                                            )})"
                                        } else {
                                            "Due ${formatRelativeDate(
                                                task.deadline,
                                                dateFormat = LocalDayloopUserPreferences.current.dateFormat
                                            )}"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isOverdue) colors.priorityUrgentContent else colors.priorityHighContent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Recommendation Natural Explanation Box
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceTinted.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = rec.explanation,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    lineHeight = 18.sp
                                ),
                                color = colors.brandPrimaryText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }

                        // Simplified Action Hierarchy: Primary "Start Task", Secondary "See Another" & "View Details"
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onStartFocusSession(task, availableMinutes)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ForestGreen,
                                    contentColor = Color.White
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = DayloopIcons.Clock,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Start Task",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { onViewTaskDetails(task) }
                                ) {
                                    Text(
                                        text = "View Details",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.brandPrimaryText
                                    )
                                }

                                if (recommendations.size > 1) {
                                    OutlinedButton(
                                        onClick = {
                                            recommendationIndex = (recommendationIndex + 1) % recommendations.size
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text(
                                            text = "See Another",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = colors.brandPrimaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // No task matching selected inputs
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceSecondary
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Nothing fits your available time perfectly.",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Try adjusting your time or energy selection to see other tasks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowSection(
    question: String,
    helperText: String? = null,
    content: @Composable () -> Unit
) {
    val colors = DayloopTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Column {
            Text(
                text = question,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = colors.textPrimary
            )
            if (helperText != null) {
                Text(
                    text = helperText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        content()
    }
}

@Composable
private fun TimeChoicePill(
    label: String,
    selected: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) ForestGreen else colors.surfaceSecondary,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "time_pill_bg"
    )
    val fg by animateColorAsState(
        targetValue = when {
            selected && colors.isDark -> PineGreen
            selected -> Color.White
            else -> colors.textPrimary
        },
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "time_pill_fg"
    )

    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun StepperButton(
    label: String,
    onClick: () -> Unit
) {
    val colors = DayloopTheme.colors
    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceTinted)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = colors.brandPrimaryText
        )
    }
}

@Composable
private fun EnergySelectionOptions(
    selectedEnergy: FlowEnergy,
    reducedMotion: Boolean,
    onSelectEnergy: (FlowEnergy) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FlowEnergy.entries.forEach { energy ->
            val isSelected = energy == selectedEnergy
            val description = when (energy) {
                FlowEnergy.LOW -> "I need something light."
                FlowEnergy.MEDIUM -> "I'm ready for a normal task."
                FlowEnergy.HIGH -> "I'm ready for something challenging."
            }

            val bg by animateColorAsState(
                targetValue = if (isSelected) colors.surfaceTinted else colors.surfaceSecondary,
                animationSpec = DayloopMotion.fastSpec(reducedMotion),
                label = "energy_bg"
            )
            val border by animateColorAsState(
                targetValue = if (isSelected) ForestGreen else Color.Transparent,
                animationSpec = DayloopMotion.fastSpec(reducedMotion),
                label = "energy_border"
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectEnergy(energy) }
                    .semantics { this.selected = isSelected },
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = BorderStroke(if (isSelected) 1.5.dp else 0.dp, border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) ForestGreen else colors.borderSubtle),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = energy.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = if (isSelected) colors.brandPrimaryText else colors.textPrimary
                        )
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Flow Engine Sheet (Light)")
@Composable
private fun FlowEngineSheetLightPreview() {
    DAYLOOPTheme(darkTheme = false) {
        Surface(color = DayloopTheme.colors.surfacePrimary) {
            FlowEngineContent(
                tasks = sampleDashboardTasks(),
                onStartFocusSession = { _, _ -> },
                onViewTaskDetails = {},
                onAddTask = {},
                onDismiss = {}
            )
        }
    }
}
