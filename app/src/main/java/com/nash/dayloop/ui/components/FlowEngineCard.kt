package com.nash.dayloop.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import com.nash.dayloop.ui.model.FlowEnergy
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskPriority
import com.nash.dayloop.ui.flow.FlowRecommendationResult
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion

@Composable
fun FlowEngineCard(
    pendingTaskCount: Int,
    recommendation: FlowRecommendationResult?,
    availableMinutes: Int,
    currentEnergy: FlowEnergy,
    onFindNextTaskClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val shape = RoundedCornerShape(
        topStart = 30.dp,
        topEnd = 30.dp,
        bottomEnd = 12.dp,
        bottomStart = 30.dp
    )
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "flow_hero_button_scale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        colors.flowSurfaceDeep,
                        colors.flowSurface,
                        colors.flowSurfaceAccent
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val ribbon = Path().apply {
                moveTo(size.width * 0.70f, -size.height * 0.10f)
                cubicTo(
                    size.width * 1.08f,
                    size.height * 0.02f,
                    size.width * 1.04f,
                    size.height * 0.42f,
                    size.width * 0.78f,
                    size.height * 0.47f
                )
                cubicTo(
                    size.width * 0.48f,
                    size.height * 0.53f,
                    size.width * 0.62f,
                    size.height * 0.90f,
                    size.width * 1.08f,
                    size.height * 0.82f
                )
            }
            drawPath(
                path = ribbon,
                color = colors.brandSage.copy(alpha = 0.14f),
                style = Stroke(width = 28.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = ribbon,
                color = colors.brandMint.copy(alpha = 0.30f),
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )

            val focusAperture = Path().apply {
                moveTo(size.width * 0.72f, size.height * 0.30f)
                cubicTo(
                    size.width * 0.83f,
                    size.height * 0.15f,
                    size.width * 0.98f,
                    size.height * 0.22f,
                    size.width * 1.04f,
                    size.height * 0.34f
                )
                cubicTo(
                    size.width * 0.94f,
                    size.height * 0.47f,
                    size.width * 0.82f,
                    size.height * 0.45f,
                    size.width * 0.72f,
                    size.height * 0.30f
                )
                close()
            }
            drawPath(
                path = focusAperture,
                color = colors.brandMint.copy(alpha = 0.06f)
            )
            drawPath(
                path = focusAperture,
                color = colors.brandSage.copy(alpha = 0.28f),
                style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(
                color = colors.accentYellow.copy(alpha = 0.82f),
                radius = 2.5.dp.toPx(),
                center = Offset(size.width * 0.88f, size.height * 0.32f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                    Text(
                        text = "Flow Engine",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.flowContent
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.flowChipContainer)
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (pendingTaskCount == 0) "All clear" else "$pendingTaskCount open",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.flowContentMuted
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "What deserves\nyour focus?",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 32.sp,
                        lineHeight = 37.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.7).sp
                    ),
                    color = colors.flowContent
                )
                Text(
                    text = "A next-task suggestion shaped by your time, energy and deadlines.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.flowContentMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowSettingChip(
                        icon = DayloopIcons.Clock,
                        label = "Available time",
                        value = "$availableMinutes min",
                        modifier = Modifier.weight(1f),
                        onClick = onFindNextTaskClick
                    )
                    FlowSettingChip(
                        icon = DayloopIcons.Bolt,
                        label = "Energy",
                        value = currentEnergy.label,
                        modifier = Modifier.weight(1f),
                        onClick = onFindNextTaskClick
                    )
                }
            }

            AnimatedContent(
                targetState = recommendation,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(DayloopMotion.fastSpec(true)) togetherWith
                            fadeOut(DayloopMotion.fastSpec(true))
                    } else {
                        (
                            fadeIn(DayloopMotion.fastSpec()) +
                                slideInVertically(DayloopMotion.fastSpec()) { it / 6 }
                            ) togetherWith (
                            fadeOut(DayloopMotion.fastSpec()) +
                                slideOutVertically(DayloopMotion.fastSpec()) { -it / 8 }
                            )
                    }
                },
                label = "flow_hero_recommendation"
            ) { currentRecommendation ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.flowChipContainer,
                    border = BorderStroke(
                        1.dp,
                        colors.flowContent.copy(alpha = 0.10f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = DayloopIcons.Target,
                                contentDescription = null,
                                tint = colors.brandSage,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = if (currentRecommendation == null) {
                                    if (pendingTaskCount == 0) "Nothing in the queue" else "Your next match"
                                } else {
                                    "Suggested next"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.flowContentMuted
                            )

                            currentRecommendation?.let { result ->
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = if (result.isExactMatch) {
                                        "Fits your time"
                                    } else {
                                        "${result.task.durationMinutes - availableMinutes} min over"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (result.isExactMatch) {
                                        colors.brandSage
                                    } else {
                                        colors.accentYellow
                                    }
                                )
                            }
                        }

                        Text(
                            text = currentRecommendation?.task?.title
                                ?: if (pendingTaskCount == 0) {
                                    "You're all caught up."
                                } else {
                                    "No task fits this focus window."
                                },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.flowContent,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        currentRecommendation?.let { result ->
                            Text(
                                text = "${result.task.durationMinutes} min · ${result.task.priority.label} priority",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.brandSage
                            )
                            Text(
                                text = result.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.flowContentMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        } ?: Text(
                            text = if (pendingTaskCount == 0) {
                                "Add a task when you're ready for a new focus."
                            } else {
                                "Try adjusting your time or energy to surface another fit."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.flowContentMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Button(
                onClick = onFindNextTaskClick,
                interactionSource = interactionSource,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .graphicsLayer {
                        scaleX = buttonScale
                        scaleY = buttonScale
                    },
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentYellow,
                    contentColor = colors.flowSurfaceDeep
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Find my next task",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Refresh your focus match",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.flowSurfaceDeep.copy(alpha = 0.82f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.flowSurfaceDeep.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = DayloopIcons.ArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowSettingChip(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = DayloopTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.flowChipContainer)
            .clickable(onClick = onClick, role = Role.Button)
            .semantics {
                contentDescription = "Adjust $label. Current value: $value."
            }
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.brandSage,
            modifier = Modifier.size(16.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.flowContentMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.flowContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = DayloopIcons.ChevronRight,
            contentDescription = null,
            tint = colors.flowContentMuted,
            modifier = Modifier.size(13.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlowEnginePickerSheet(
    selectedMinutes: Int,
    selectedEnergy: FlowEnergy,
    recommendedTask: TaskItem?,
    onSelectMinutes: (Int) -> Unit,
    onSelectEnergy: (FlowEnergy) -> Unit,
    onCompleteRecommended: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = DayloopTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timeOptions = listOf(15, 30, 45, 60)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfacePrimary,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Flow Engine",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Text(
                    text = "Set your time and energy to surface the right next task.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Available time",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    timeOptions.forEach { minutes ->
                        val selected = selectedMinutes == minutes
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectMinutes(minutes) },
                            label = {
                                Text(
                                    text = if (minutes == 60) "60m+" else "${minutes}m",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.surfaceSecondary,
                                labelColor = colors.textPrimary,
                                selectedContainerColor = colors.brandPrimary,
                                selectedLabelColor = colors.onBrandPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color.Transparent,
                                selectedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Current energy",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowEnergy.entries.forEach { energy ->
                        val selected = selectedEnergy == energy
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectEnergy(energy) },
                            label = {
                                Text(
                                    text = energy.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.surfaceSecondary,
                                labelColor = colors.textPrimary,
                                selectedContainerColor = colors.brandPrimary,
                                selectedLabelColor = colors.onBrandPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color.Transparent,
                                selectedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceSecondary
            ) {
                if (recommendedTask != null) {
                    val accent = when (recommendedTask.priority) {
                        TaskPriority.URGENT -> colors.priorityUrgentContent
                        TaskPriority.HIGH -> colors.priorityHighContent
                        TaskPriority.MEDIUM -> colors.priorityMediumContent
                        TaskPriority.LOW -> colors.priorityLowContent
                    }
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Recommended next",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.brandPrimaryText
                        )
                        Text(
                            text = recommendedTask.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${recommendedTask.durationMinutes} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "${recommendedTask.priority.label} priority",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = accent
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    onCompleteRecommended(recommendedTask.id)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.brandPrimary,
                                    contentColor = colors.onBrandPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = DayloopIcons.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Mark done",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(
                                    text = "Close",
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Every task is complete",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Enjoy the breathing room or add new tasks in the Tasks tab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}
