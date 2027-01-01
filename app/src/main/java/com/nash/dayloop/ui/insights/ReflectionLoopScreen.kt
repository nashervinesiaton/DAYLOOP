package com.nash.dayloop.ui.insights

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nash.dayloop.data.ReflectionCalculator
import com.nash.dayloop.data.ReflectionRepository
import com.nash.dayloop.data.ReflectionWeekSummary
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.components.DayloopHeroHeader
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion
import com.nash.dayloop.data.settings.DateDisplayFormat
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle as DateTextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

@Composable
fun ReflectionLoopScreen(
    repository: ReflectionRepository?,
    topPadding: Dp,
    bottomClearance: Dp,
    onOpenTasks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val preferences = LocalDayloopUserPreferences.current
    val weekStartsOn = preferences.weekStart.dayOfWeek
    val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(weekStartsOn))
    var selectedWeekStartEpochDay by rememberSaveable {
        mutableLongStateOf(currentWeekStart.toEpochDay())
    }
    val weekStart = LocalDate.ofEpochDay(selectedWeekStartEpochDay)
        .with(TemporalAdjusters.previousOrSame(weekStartsOn))
    LaunchedEffect(weekStartsOn) {
        selectedWeekStartEpochDay = weekStart.toEpochDay()
    }
    val weekEnd = weekStart.plusDays(6)
    val zoneId = remember { java.time.ZoneId.systemDefault() }
    val weekFlow = remember(repository, weekStart, today, zoneId, weekStartsOn) {
        repository?.observeWeek(weekStart, today, zoneId, weekStartsOn)
    }
    val emptySummary = remember(weekStart, today, weekStartsOn) {
        ReflectionCalculator.calculate(
            weekStart,
            today,
            emptyList(),
            emptyList(),
            zoneId,
            weekStartsOn
        )
            .copy(isLoading = repository != null)
    }
    val summaryState = if (weekFlow != null) {
        weekFlow.collectAsState(initial = emptySummary)
    } else {
        remember(emptySummary) { androidx.compose.runtime.mutableStateOf(emptySummary) }
    }
    val summary = summaryState.value
    val defaultSelectedDate = if (weekStart == currentWeekStart) today else weekStart
    var selectedDateEpochDay by rememberSaveable(selectedWeekStartEpochDay) {
        mutableLongStateOf(defaultSelectedDate.toEpochDay())
    }
    val selectedDate = LocalDate.ofEpochDay(selectedDateEpochDay)
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = topPadding + 14.dp,
            bottom = bottomClearance + 18.dp,
            start = 20.dp,
            end = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(19.dp)
    ) {
        item(key = "reflection_header") {
            ReflectionHeader(
                weekStart = weekStart,
                weekEnd = weekEnd,
                currentWeekStart = currentWeekStart,
                dateFormat = preferences.dateFormat,
                onPreviousWeek = {
                    selectedWeekStartEpochDay = weekStart.minusWeeks(1).toEpochDay()
                },
                onNextWeek = {
                    if (weekStart < currentWeekStart) {
                        selectedWeekStartEpochDay = weekStart.plusWeeks(1).toEpochDay()
                    }
                },
                onCurrentWeek = {
                    selectedWeekStartEpochDay = currentWeekStart.toEpochDay()
                }
            )
        }

        if (summary.isLoading) {
            item(key = "reflection_loading") {
                LoadingReflectionCard()
            }
        } else {
            item(key = "reflection_overview_heading") {
                SectionHeading(
                    title = "Weekly overview",
                    subtitle = "A clear view of what moved forward."
                )
            }

            item(key = "reflection_overview") {
                WeeklyOverview(summary, reducedMotion)
            }

            if (summary.hasNoTasksOrHistory) {
                item(key = "reflection_no_tasks") {
                    NoTasksCard(onOpenTasks)
                }
            }

            item(key = "reflection_trends_heading") {
                SectionHeading(
                    title = "Your week",
                    subtitle = "Completed tasks, Monday through Sunday."
                )
            }

            item(key = "reflection_trends") {
                WeeklyCompletionChart(
                    summary = summary,
                    today = today,
                    selectedDate = selectedDate,
                    onSelectDate = { selectedDateEpochDay = it.toEpochDay() },
                    reducedMotion = reducedMotion
                )
            }

            item(key = "reflection_time_heading") {
                SectionHeading(
                    title = "Time insights",
                    subtitle = "Based only on durations recorded in focus sessions."
                )
            }

            item(key = "reflection_time") {
                TimeInsightsCard(summary, reducedMotion)
            }

            item(key = "reflection_patterns_heading") {
                SectionHeading(
                    title = "Productivity patterns",
                    subtitle = "Patterns need enough activity to be meaningful."
                )
            }

            item(key = "reflection_patterns") {
                ProductivityPatternsCard(
                    summary = summary,
                    isCurrentWeek = weekStart == currentWeekStart
                )
            }

            item(key = "reflection_notes_heading") {
                SectionHeading(
                    title = "Weekly reflection",
                    subtitle = "Small observations from your recorded activity."
                )
            }

            item(key = "reflection_notes") {
                WeeklyReflectionCard(summary)
            }
        }
    }
}

@Composable
private fun ReflectionHeader(
    weekStart: LocalDate,
    weekEnd: LocalDate,
    currentWeekStart: LocalDate,
    dateFormat: DateDisplayFormat,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onCurrentWeek: () -> Unit
) {
    val colors = DayloopTheme.colors
    val locale = Locale.getDefault()
    val range = remember(weekStart, weekEnd, dateFormat, locale) {
        DayloopDateTimeFormatter.formatDateRange(weekStart, weekEnd, dateFormat, locale)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DayloopHeroHeader(
            title = "Reflection Loop",
            subtitle = "Understand your progress. Find your rhythm.",
            icon = DayloopIcons.Insights
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceSecondary
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WeekArrow(
                    description = "Previous week",
                    enabled = true,
                    pointsLeft = true,
                    onClick = onPreviousWeek
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (weekStart == currentWeekStart) {
                            "This week"
                        } else {
                            "Week of ${DayloopDateTimeFormatter.formatDate(weekStart, dateFormat, locale)}"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = range,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
                if (weekStart != currentWeekStart) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceTinted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onCurrentWeek)
                    ) {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.brandPrimaryText,
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    WeekArrow(
                        description = "Next week",
                        enabled = false,
                        pointsLeft = false,
                        onClick = onNextWeek
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekArrow(
    description: String,
    enabled: Boolean,
    pointsLeft: Boolean,
    onClick: () -> Unit
) {
    val colors = DayloopTheme.colors
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (enabled) colors.surfacePrimary else Color.Transparent)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                contentDescription = description
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = DayloopIcons.ChevronRight,
            contentDescription = null,
            tint = if (enabled) colors.textPrimary else colors.textTertiary.copy(alpha = 0.55f),
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { if (pointsLeft) scaleX = -1f }
        )
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    val colors = DayloopTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun WeeklyOverview(summary: ReflectionWeekSummary, reducedMotion: Boolean) {
    val colors = DayloopTheme.colors
    val animatedRate by animateIntAsState(
        targetValue = summary.completionRatePercent ?: 0,
        animationSpec = DayloopMotion.spec(DayloopMotion.ProgressDuration, reducedMotion),
        label = "reflection_completion_rate"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = (summary.completionRatePercent ?: 0) / 100f,
        animationSpec = DayloopMotion.spec(DayloopMotion.ProgressDuration, reducedMotion),
        label = "reflection_completion_progress"
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.brandDeep
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CompletionRateRing(
                        percentage = summary.completionRatePercent?.let { animatedRate },
                        progress = animatedProgress
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "Completion rate",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.brandSage
                        )
                        Text(
                            text = if (summary.completionRatePercent == null) {
                                "No tasks in scope yet"
                            } else {
                                "${summary.completedTaskCount} of ${summary.completionRateDenominator} tasks"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Distinct tasks completed or still planned or due this week.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OverviewMetric(
                title = "Completed",
                value = summary.completedTaskCount.toString(),
                modifier = Modifier.weight(1f)
            )
            OverviewMetric(
                title = "Postponed",
                value = summary.postponedTaskCount.toString(),
                modifier = Modifier.weight(1f)
            )
            OverviewMetric(
                title = "Still open",
                value = summary.unfinishedTaskCount.toString(),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CompletionRateRing(percentage: Int?, progress: Float) {
    val colors = DayloopTheme.colors
    Box(
        modifier = Modifier
            .size(88.dp)
            .semantics {
                contentDescription = percentage?.let { "Completion rate $it percent" }
                    ?: "No completion rate available"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 7.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
            val arcSize = Size(diameter, diameter)
            drawArc(
                color = Color.White.copy(alpha = 0.2f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            if (progress > 0f) {
                val sweep = 360f * progress.coerceIn(0f, 1f)
                drawArc(
                    color = colors.brandSage,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                val angle = Math.toRadians((-90f + sweep).toDouble())
                val radius = diameter / 2f
                drawCircle(
                    color = colors.accentYellow,
                    radius = strokeWidth / 2f,
                    center = Offset(
                        x = size.width / 2f + radius * cos(angle).toFloat(),
                        y = size.height / 2f + radius * sin(angle).toFloat()
                    )
                )
            }
        }
        Text(
            text = percentage?.let { "$it%" } ?: "—",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = Color.White
        )
    }
}

@Composable
private fun OverviewMetric(title: String, value: String, modifier: Modifier = Modifier) {
    val colors = DayloopTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(17.dp),
        color = colors.surfaceSecondary
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textPrimary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WeeklyCompletionChart(
    summary: ReflectionWeekSummary,
    today: LocalDate,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    reducedMotion: Boolean
) {
    val colors = DayloopTheme.colors
    val locale = Locale.getDefault()
    val selectedCount = summary.dailyCompletions
        .firstOrNull { it.date == selectedDate }
        ?.taskCount
        ?: 0
    val selectedLabel = DayloopDateTimeFormatter.formatDate(
        selectedDate,
        LocalDayloopUserPreferences.current.dateFormat,
        locale,
        includeWeekday = true
    )
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = colors.surfaceSecondary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Text(
                    text = "$selectedCount ${if (selectedCount == 1) "task" else "tasks"}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.brandPrimaryText
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                val maximum = summary.dailyCompletions.maxOfOrNull { it.taskCount } ?: 0
                summary.dailyCompletions.forEach { day ->
                    CompletionDayBar(
                        date = day.date,
                        count = day.taskCount,
                        maximum = maximum,
                        isSelected = day.date == selectedDate,
                        isToday = day.date == today,
                        isMostProductive = summary.hasSufficientPatternData &&
                            day.date.dayOfWeek in summary.busiestWeekdays,
                        onClick = { onSelectDate(day.date) },
                        reducedMotion = reducedMotion,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (summary.completedTaskCount == 0) {
                Text(
                    text = "No completions recorded for this week yet. Complete a task to start your daily trend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun CompletionDayBar(
    date: LocalDate,
    count: Int,
    maximum: Int,
    isSelected: Boolean,
    isToday: Boolean,
    isMostProductive: Boolean,
    onClick: () -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val locale = Locale.getDefault()
    val shortDay = date.dayOfWeek.getDisplayName(DateTextStyle.SHORT, locale).take(3)
    val fraction by animateFloatAsState(
        targetValue = if (maximum == 0) 0f else count.toFloat() / maximum,
        animationSpec = DayloopMotion.spec(DayloopMotion.ProgressDuration, reducedMotion),
        label = "completion_bar_${date.toEpochDay()}"
    )
    val selectionSurface by animateColorAsState(
        targetValue = if (isSelected) colors.surfacePrimary else Color.Transparent,
        animationSpec = DayloopMotion.spec(DayloopMotion.FastDuration, reducedMotion),
        label = "completion_selection_${date.toEpochDay()}"
    )
    val barColor by animateColorAsState(
        targetValue = if (isSelected || isMostProductive) colors.brandPrimary else colors.brandMint,
        animationSpec = DayloopMotion.spec(DayloopMotion.FastDuration, reducedMotion),
        label = "completion_color_${date.toEpochDay()}"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .background(selectionSurface)
            .clickable(
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                contentDescription = buildString {
                    append("$shortDay, $count tasks completed")
                    if (isToday) append(", today")
                    if (isMostProductive) append(", most completions")
                }
                selected = isSelected
            }
            .padding(horizontal = 1.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(
                modifier = Modifier
                    .width(20.dp)
                    .fillMaxHeight()
            ) {
                val radius = CornerRadius(size.width / 2f)
                drawRoundRect(
                    color = colors.brandSage.copy(alpha = 0.42f),
                    cornerRadius = radius
                )
                if (fraction > 0f) {
                    val barHeight = (size.height * fraction).coerceAtLeast(5.dp.toPx())
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(0f, size.height - barHeight),
                        size = Size(size.width, barHeight),
                        cornerRadius = radius
                    )
                }
            }
        }
        Text(
            text = shortDay,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected || isToday || isMostProductive) {
                    FontWeight.Bold
                } else {
                    FontWeight.Medium
                }
            ),
            color = when {
                isSelected || isMostProductive -> colors.brandPrimaryText
                isToday -> colors.brandPrimary
                else -> colors.textSecondary
            },
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (isToday) colors.accentYellow else Color.Transparent)
        )
    }
}

@Composable
private fun TimeInsightsCard(summary: ReflectionWeekSummary, reducedMotion: Boolean) {
    val colors = DayloopTheme.colors
    if (summary.focusSessionCount == 0) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surfaceSecondary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 17.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "No focus durations recorded this week.",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Text(
                    text = "Start a Flow session and complete a task there to record actual time. Tasks without recorded durations are not included.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surfaceSecondary
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FocusMetric(
                        label = "Focus time",
                        value = formatMinutes(summary.recordedFocusMinutes),
                        valueColor = colors.brandPrimaryText,
                        modifier = Modifier.weight(1.15f)
                    )
                    FocusMetric(
                        label = "Sessions",
                        value = summary.focusSessionCount.toString(),
                        valueColor = colors.textPrimary,
                        modifier = Modifier.weight(0.8f)
                    )
                    FocusMetric(
                        label = "Avg. session",
                        value = summary.averageFocusMinutes?.let(::formatMinutes) ?: "—",
                        valueColor = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(
                text = "Only completed sessions with recorded actual durations are included.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            androidx.compose.material3.HorizontalDivider(color = colors.divider)

            Text(
                text = "Estimated vs actual",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            if (summary.comparisonSessionCount == 0) {
                Text(
                    text = "Recorded focus time is available, but no matching task estimates were recorded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            } else {
                val estimated = summary.estimatedComparisonMinutes ?: 0L
                val actual = summary.actualComparisonMinutes ?: 0L
                val maximum = max(estimated, actual).coerceAtLeast(1L)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceSecondary
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DurationComparisonLine(
                            label = "Estimated",
                            minutes = estimated,
                            fraction = estimated.toFloat() / maximum,
                            color = colors.brandSage,
                            reducedMotion = reducedMotion
                        )
                        DurationComparisonLine(
                            label = "Actual",
                            minutes = actual,
                            fraction = actual.toFloat() / maximum,
                            color = colors.brandPrimary,
                            reducedMotion = reducedMotion
                        )
                    }
                }
                val difference = actual - estimated
                val comparisonText = when {
                    difference > 0 -> "${formatMinutes(difference)} more than estimated"
                    difference < 0 -> "${formatMinutes(-difference)} less than estimated"
                    else -> "Matched the estimate"
                }
                Text(
                    text = "$comparisonText across ${summary.comparisonSessionCount} recorded " +
                        "${if (summary.comparisonSessionCount == 1) "session" else "sessions"}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        difference == 0L -> colors.textSecondary
                        difference > 0L -> colors.accentCoral
                        else -> colors.brandPrimaryText
                    }
                )
            }
        }
    }
}

@Composable
private fun FocusMetric(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DayloopTheme.colors.textSecondary,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun DurationComparisonLine(
    label: String,
    minutes: Long,
    fraction: Float,
    color: Color,
    reducedMotion: Boolean
) {
    val colors = DayloopTheme.colors
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = DayloopMotion.spec(DayloopMotion.ProgressDuration, reducedMotion),
        label = "duration_comparison_$label"
    )
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            Text(
                formatMinutes(minutes),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(colors.brandSage.copy(alpha = 0.42f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun ProductivityPatternsCard(
    summary: ReflectionWeekSummary,
    isCurrentWeek: Boolean
) {
    val colors = DayloopTheme.colors
    val comparison = when {
        summary.weekOverWeekChange == null ->
            "No previous-week activity to compare yet."
        summary.weekOverWeekChange > 0 ->
            "You completed ${summary.weekOverWeekChange} more ${if (summary.weekOverWeekChange == 1) "task" else "tasks"} ${if (isCurrentWeek) "through today than on the same days last week." else "than last week."}"
        summary.weekOverWeekChange < 0 ->
            "You completed ${-summary.weekOverWeekChange} fewer ${if (summary.weekOverWeekChange == -1) "task" else "tasks"} ${if (isCurrentWeek) "through today than on the same days last week." else "than last week."}"
        else ->
            "Your completion count matches ${if (isCurrentWeek) "the same days last week." else "last week."}"
    }
    val changeMarker = summary.weekOverWeekChange?.let { change ->
        when {
            change > 0 -> "+$change"
            change < 0 -> change.toString()
            else -> "0"
        }
    } ?: "—"
    val markerColor = when {
        summary.weekOverWeekChange == null -> colors.textSecondary
        summary.weekOverWeekChange > 0 -> colors.brandPrimaryText
        summary.weekOverWeekChange < 0 -> colors.accentCoral
        else -> colors.textPrimary
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surfaceSecondary
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceTinted),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = changeMarker,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = markerColor
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Week over week",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = comparison,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        if (!summary.hasSufficientPatternData) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "More activity needed",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Text(
                    text = "At least five completed tasks across three weekdays are needed before weekday patterns are shown.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        } else {
            WeekdayPattern(
                label = "Most completions",
                weekdays = summary.busiestWeekdays,
                summary = summary,
                chooseMaximum = true
            )
            androidx.compose.material3.HorizontalDivider(color = colors.divider)
            WeekdayPattern(
                label = "Fewest completions",
                weekdays = summary.leastBusyWeekdays,
                summary = summary,
                chooseMaximum = false
            )
        }
    }
}

@Composable
private fun WeekdayPattern(
    label: String,
    weekdays: List<DayOfWeek>,
    summary: ReflectionWeekSummary,
    chooseMaximum: Boolean
) {
    val colors = DayloopTheme.colors
    val date = weekdays.firstOrNull()?.let { dayOfWeek ->
        summary.dailyCompletions.firstOrNull { it.date.dayOfWeek == dayOfWeek }?.date
    }
    val count = date?.let { day ->
        summary.dailyCompletions.firstOrNull { it.date == day }?.taskCount
    } ?: 0
    val locale = Locale.getDefault()
    val weekdayNames = when {
        weekdays.isEmpty() -> "Not enough data"
        else -> weekdays.joinToString(", ") {
            it.getDisplayName(DateTextStyle.SHORT, locale).take(3)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (chooseMaximum) colors.brandPrimary else colors.brandSage)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            Text(
                text = weekdayNames,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (chooseMaximum) colors.brandPrimaryText else colors.textPrimary
            )
            Text(
                text = if (count == 1) "task" else "tasks",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun WeeklyReflectionCard(summary: ReflectionWeekSummary) {
    val colors = DayloopTheme.colors
    val observations = ReflectionCalculator.observations(summary)
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = colors.surfaceTinted
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            observations.firstOrNull()?.let { leadObservation ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .width(3.dp)
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(colors.accentYellow)
                    )
                    Text(
                        text = leadObservation,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }
            }
            observations.drop(1).forEach { observation ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.brandPrimary)
                    )
                    Text(
                        text = observation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                }
            }
            if (summary.hasNoTasksOrHistory) {
                Text(
                    text = "Insights update as your task completions and focus sessions are recorded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun NoTasksCard(onOpenTasks: () -> Unit) {
    val colors = DayloopTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfacePrimary,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "No tasks yet",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = "Create a task and use DAYLOOP as usual. Your real completion and focus history will build your reflections over time.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Button(
                onClick = onOpenTasks,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.brandPrimary)
            ) {
                Text(
                    text = "Go to tasks",
                    color = if (colors.isDark) Color(0xFF164F35) else Color.White
                )
            }
        }
    }
}

@Composable
private fun LoadingReflectionCard() {
    val colors = DayloopTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfacePrimary,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = colors.brandPrimary,
                strokeWidth = 2.dp
            )
            Text(
                text = "Loading your recorded activity…",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
    }
}

private fun formatMinutes(minutes: Long): String {
    val hours = minutes / 60
    val remainingMinutes = minutes % 60
    return if (hours == 0L) {
        "${remainingMinutes}m"
    } else {
        "${hours}h ${remainingMinutes}m"
    }
}
