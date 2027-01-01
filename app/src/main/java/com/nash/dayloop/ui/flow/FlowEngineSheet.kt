package com.nash.dayloop.ui.flow

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import java.time.LocalDate
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.model.FlowEnergy
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskStatus
import com.nash.dayloop.ui.model.sampleDashboardTasks
import com.nash.dayloop.ui.tasks.containerColor
import com.nash.dayloop.ui.tasks.formatRelativeDate
import com.nash.dayloop.ui.tasks.isDeadlineOverdue
import com.nash.dayloop.ui.tasks.textColor
import com.nash.dayloop.ui.theme.DAYLOOPTheme
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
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
@OptIn(ExperimentalLayoutApi::class)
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
    val preferences = LocalDayloopUserPreferences.current
    val dateFormat = preferences.dateFormat
    val today = remember { LocalDate.now() }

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
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        FlowEngineHeader(
            openTaskCount = pendingTasks.size,
            onDismiss = onDismiss
        )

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
            FlowSessionContext(
                availableMinutes = availableMinutes,
                currentEnergy = currentEnergy
            )

            // Time selection
            FlowSection(
                question = "Available time"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                }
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
                            }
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

            // Energy selection
            FlowSection(question = "Your energy") {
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

            // Recommended task
            if (hasRevealedResult && currentRecommendation != null) {
                AnimatedContent(
                    targetState = currentRecommendation,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(DayloopMotion.fastSpec(true)) togetherWith
                                fadeOut(DayloopMotion.fastSpec(true))
                        } else {
                            (
                                fadeIn(DayloopMotion.fastSpec()) +
                                    slideInVertically(DayloopMotion.fastSpec()) { it / 10 }
                                ) togetherWith (
                                fadeOut(DayloopMotion.fastSpec()) +
                                    slideOutVertically(DayloopMotion.fastSpec()) { -it / 10 }
                                )
                        }
                    },
                    label = "flow_recommendation_transition"
                ) { rec ->
                    val task = rec.task
                    val isOverdue = isDeadlineOverdue(task.deadline, task.isCompleted, today)
                    val isDueToday = task.deadline == today

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surfacePrimary,
                        border = BorderStroke(1.dp, colors.brandPrimary.copy(alpha = 0.32f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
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
                                    text = if (rec.isExactMatch) "Best fit" else "Closest match",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.brandPrimaryText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            if (recommendations.size > 1) {
                                Text(
                                    text = "${recommendationIndex + 1} of ${recommendations.size}",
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
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }

                            if (task.scheduledTime != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.surfaceTinted
                                ) {
                                    Text(
                                        text = "At ${DayloopDateTimeFormatter.formatTime(
                                            task.scheduledTime,
                                            preferences.timeFormat
                                        )}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = colors.brandPrimaryText,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            if (task.status == TaskStatus.IN_PROGRESS) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.surfaceTinted
                                ) {
                                    Text(
                                        text = task.status.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.brandPrimaryText,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            if (task.deadline != null) {
                                val deadlineIsUrgent = isOverdue || isDueToday
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (deadlineIsUrgent) {
                                        colors.priorityUrgentContainer
                                    } else {
                                        colors.priorityHighContainer
                                    }
                                ) {
                                    Text(
                                        text = if (isOverdue) {
                                            "Overdue"
                                        } else if (isDueToday) {
                                            "Due today"
                                        } else {
                                            "Due ${formatRelativeDate(
                                                task.deadline,
                                                today,
                                                dateFormat
                                            )}"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (deadlineIsUrgent) {
                                            colors.priorityUrgentContent
                                        } else {
                                            colors.priorityHighContent
                                        },
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // Why this recommendation fits the current focus window.
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceTinted
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = "Why it fits",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.brandPrimaryText
                                )
                                Text(
                                    text = rec.explanation,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        lineHeight = 18.sp
                                    ),
                                    color = colors.textPrimary
                                )
                            }
                        }

                        // Start the recommended focus session or explore another candidate.
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Button(
                                onClick = {
                                    onStartFocusSession(task, availableMinutes)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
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
                                        text = "Start focus · $availableMinutes min",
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
                                            text = "Choose another",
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
private fun FlowEngineHeader(
    openTaskCount: Int,
    onDismiss: () -> Unit
) {
    val colors = DayloopTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.flowSurfaceDeep
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.flowChipContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = DayloopIcons.Target,
                        contentDescription = null,
                        tint = colors.brandSage,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = "Flow Engine",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.brandSage
                    )
                    Text(
                        text = "Find your focus",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = colors.flowContent
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.flowChipContainer)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .semantics { contentDescription = "Close Flow Engine" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = DayloopIcons.Close,
                        contentDescription = null,
                        tint = colors.flowContentMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "A next step matched to your time, energy and deadlines.",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.flowContentMuted
                )
                Text(
                    text = if (openTaskCount == 0) "All clear" else "$openTaskCount open",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.brandSage
                )
            }
        }
    }
}

@Composable
private fun FlowSessionContext(
    availableMinutes: Int,
    currentEnergy: FlowEnergy
) {
    val colors = DayloopTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceSecondary
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Icon(
                    imageVector = DayloopIcons.Clock,
                    contentDescription = null,
                    tint = colors.brandPrimaryText,
                    modifier = Modifier.size(17.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Available time",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "$availableMinutes min",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textPrimary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .width(1.dp)
                    .height(32.dp)
                    .background(colors.divider)
            )

            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Icon(
                    imageVector = DayloopIcons.Bolt,
                    contentDescription = null,
                    tint = colors.accentYellow,
                    modifier = Modifier.size(17.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Energy",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = currentEnergy.label,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun FlowSection(
    question: String,
    content: @Composable () -> Unit
) {
    val colors = DayloopTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = question,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold
            ),
            color = colors.textPrimary
        )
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
            .clip(RoundedCornerShape(14.dp))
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
            maxLines = 1,
            modifier = Modifier            .padding(horizontal = 4.dp)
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

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        FlowEnergy.entries.forEach { energy ->
            val isSelected = energy == selectedEnergy
            val description = when (energy) {
                FlowEnergy.LOW -> "Light tasks"
                FlowEnergy.MEDIUM -> "Steady tasks"
                FlowEnergy.HIGH -> "A challenge"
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
                    .weight(1f)
                    .height(66.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.RadioButton) { onSelectEnergy(energy) }
                    .semantics { this.selected = isSelected },
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = BorderStroke(if (isSelected) 1.5.dp else 0.dp, border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 5.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Spacer(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) ForestGreen else colors.borderSubtle)
                    )

                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = energy.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (isSelected) colors.brandPrimaryText else colors.textPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
