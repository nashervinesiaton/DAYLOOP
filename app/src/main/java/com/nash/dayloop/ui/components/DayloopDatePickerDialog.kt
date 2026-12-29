package com.nash.dayloop.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.ForestGreen
import com.nash.dayloop.ui.theme.rememberReducedMotion
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun DayloopDatePickerDialog(
    title: String,
    selectedDate: LocalDate?,
    onConfirm: (LocalDate?) -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = "Set date",
    today: LocalDate = LocalDate.now(),
    allowClear: Boolean = false
) {
    val colors = DayloopTheme.colors
    val locale = LocalContext.current.resources.configuration.locales[0] ?: Locale.getDefault()
    val preferences = LocalDayloopUserPreferences.current
    val reducedMotion = rememberReducedMotion()
    var visibleMonth by remember(selectedDate, today) {
        mutableStateOf(YearMonth.from(selectedDate ?: today))
    }
    var draftDate by remember(selectedDate) { mutableStateOf(selectedDate) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .width(maxWidth.coerceAtMost(420.dp))
                    .heightIn(max = maxHeight - 8.dp),
                shape = RoundedCornerShape(26.dp),
                color = colors.surfacePrimary,
                contentColor = colors.textPrimary,
                tonalElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.surfaceTinted)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (draftDate != null) ForestGreen else colors.surfaceSecondary
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = draftDate?.dayOfMonth?.toString() ?: "—",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (draftDate != null) Color.White else colors.textTertiary
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = draftDate?.let {
                                    DayloopDateTimeFormatter.formatDate(
                                        it,
                                        preferences.dateFormat,
                                        locale,
                                        includeWeekday = true
                                    )
                                } ?: "Choose a date",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary
                            )
                            Text(
                                text = when (draftDate) {
                                    null -> "No date selected"
                                    today -> "Today"
                                    else -> draftDate!!.year.toString()
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { visibleMonth = visibleMonth.minusMonths(1) },
                            modifier = Modifier.size(48.dp)
                                .semantics { contentDescription = "Previous month" }
                        ) {
                            Icon(
                                imageVector = DayloopIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = 180f }
                            )
                        }
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            AnimatedContent(
                                targetState = visibleMonth,
                                transitionSpec = {
                                    if (reducedMotion) {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    } else {
                                        fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                                    }
                                },
                                label = "calendar_month_heading"
                            ) { month ->
                                Text(
                                    text = month.format(
                                        DateTimeFormatter.ofPattern("MMMM yyyy", locale)
                                    ),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.3).sp
                                    ),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        IconButton(
                            onClick = { visibleMonth = visibleMonth.plusMonths(1) },
                            modifier = Modifier.size(48.dp)
                                .semantics { contentDescription = "Next month" }
                        ) {
                            Icon(
                                imageVector = DayloopIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = visibleMonth,
                        transitionSpec = {
                            if (reducedMotion) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                val direction = if (targetState > initialState) 1 else -1
                                (
                                    slideInHorizontally(tween(190)) { it * direction } +
                                        fadeIn(tween(150))
                                    ) togetherWith (
                                    slideOutHorizontally(tween(150)) { -it * direction } +
                                        fadeOut(tween(120))
                                    )
                            }
                        },
                        label = "calendar_month_days"
                    ) { month ->
                        CalendarMonth(
                            month = month,
                            selectedDate = draftDate,
                            today = today,
                            locale = locale,
                            reducedMotion = reducedMotion,
                            onSelectDate = { draftDate = it }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (allowClear && draftDate != null) {
                                TextButton(onClick = { draftDate = null }) {
                                    Text("Clear", color = colors.textSecondary)
                                }
                            }
                            if (draftDate != today) {
                                TextButton(
                                    onClick = {
                                        draftDate = today
                                        visibleMonth = YearMonth.from(today)
                                    }
                                ) {
                                    Text("Today", color = colors.brandPrimaryText)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel", color = colors.textSecondary)
                        }
                        Spacer(Modifier.width(4.dp))
                        Button(
                            onClick = { onConfirm(draftDate) },
                            enabled = draftDate != null || allowClear,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.semantics {
                                contentDescription = confirmLabel
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForestGreen,
                                contentColor = Color.White,
                                disabledContainerColor = colors.surfaceSecondary,
                                disabledContentColor = colors.textTertiary
                            )
                        ) {
                            Text(
                                text = if (draftDate == null && allowClear) "Clear date" else confirmLabel,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarMonth(
    month: YearMonth,
    selectedDate: LocalDate?,
    today: LocalDate,
    locale: Locale,
    reducedMotion: Boolean,
    onSelectDate: (LocalDate) -> Unit
) {
    val firstDayOfWeek = LocalDayloopUserPreferences.current.weekStart.dayOfWeek
    val weekdays = (0..6).map { firstDayOfWeek.plus(it.toLong()) }
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.SHORT, locale)
                        .take(2)
                        .replaceFirstChar { it.titlecase(locale) },
                    modifier = Modifier.weight(1f).height(30.dp)
                        .semantics {
                            contentDescription = day.getDisplayName(TextStyle.FULL, locale)
                        },
                    color = DayloopTheme.colors.textSecondary,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
        calendarDatesForMonth(month, firstDayOfWeek).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    if (date == null) {
                        Spacer(modifier = Modifier.weight(1f).height(46.dp))
                    } else {
                        CalendarDay(
                            date = date,
                            selected = date == selectedDate,
                            isToday = date == today,
                            locale = locale,
                            reducedMotion = reducedMotion,
                            onClick = { onSelectDate(date) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

internal fun calendarDatesForMonth(
    month: YearMonth,
    firstDayOfWeek: java.time.DayOfWeek
): List<List<LocalDate?>> {
    val leadingDays = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val cellCount = ((leadingDays + month.lengthOfMonth() + 6) / 7) * 7
    return (0 until cellCount)
        .map { index ->
            val dayOfMonth = index - leadingDays + 1
            if (dayOfMonth in 1..month.lengthOfMonth()) month.atDay(dayOfMonth) else null
        }
        .chunked(7)
}

@Composable
private fun CalendarDay(
    date: LocalDate,
    selected: Boolean,
    isToday: Boolean,
    locale: Locale,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) ForestGreen else Color.Transparent,
        animationSpec = tween(if (reducedMotion) 0 else 140),
        label = "calendar_day_background"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            selected -> Color.White
            isToday -> colors.brandPrimaryText
            else -> colors.textPrimary
        },
        animationSpec = tween(if (reducedMotion) 0 else 140),
        label = "calendar_day_text"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected && !reducedMotion) 1.04f else 1f,
        animationSpec = tween(if (reducedMotion) 0 else 140),
        label = "calendar_day_scale"
    )
    val dateDescription = DayloopDateTimeFormatter.formatDate(
        date,
        LocalDayloopUserPreferences.current.dateFormat,
        locale,
        includeWeekday = true
    )

    Box(
        modifier = modifier
            .height(46.dp)
            .padding(1.dp)
            .clip(CircleShape)
            .background(backgroundColor, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = dateDescription
                this.selected = selected
                role = Role.Button
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        if (isToday && !selected) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, colors.brandPrimary.copy(alpha = 0.65f))
            ) {}
        }
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Medium
            ),
            color = textColor
        )
    }
}
