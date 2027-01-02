package com.nash.dayloop.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private val timeWheelItemHeight = 46.dp
private const val timeWheelVisibleItems = 5

@Composable
fun DayloopTimePickerDialog(
    title: String,
    initialTime: LocalTime,
    is24Hour: Boolean,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = "Set time"
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    var selectedHour by remember(initialTime, is24Hour) {
        mutableStateOf(displayHourFor(initialTime.hour, is24Hour))
    }
    var selectedMinute by remember(initialTime) { mutableStateOf(initialTime.minute) }
    var isPm by remember(initialTime) { mutableStateOf(initialTime.hour >= 12) }

    val hourOfDay = hourOfDayFromSelection(selectedHour, isPm, is24Hour)
    val selectedTime = LocalTime.of(hourOfDay, selectedMinute)
    val selectedTimeLabel = selectedTime.format(
        DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", Locale.getDefault())
    )
    val hours = if (is24Hour) (0..23).toList() else (1..12).toList()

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
                shape = RoundedCornerShape(28.dp),
                color = colors.surfacePrimary,
                contentColor = colors.textPrimary,
                tonalElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Set the hour and minute",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AnimatedContent(
                            targetState = selectedTimeLabel,
                            transitionSpec = {
                                if (reducedMotion) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    fadeIn(tween(130)) togetherWith fadeOut(tween(90))
                                }
                            },
                            label = "selected_time_preview"
                        ) { label ->
                            Text(
                                text = label,
                                modifier = Modifier.semantics {
                                    contentDescription = "Selected time $label"
                                },
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 42.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-1.5).sp
                                ),
                                color = colors.brandPrimaryText
                            )
                        }
                        Text(
                            text = if (is24Hour) "24-hour" else "12-hour",
                            modifier = Modifier.padding(bottom = 7.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textTertiary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NumberWheel(
                            label = "Hour",
                            values = hours,
                            selectedValue = selectedHour,
                            reducedMotion = reducedMotion,
                            modifier = Modifier.weight(1f),
                            onValueSelected = { selectedHour = it }
                        )
                        Text(
                            text = ":",
                            modifier = Modifier.padding(top = 25.dp),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textTertiary
                        )
                        NumberWheel(
                            label = "Minute",
                            values = (0..59).toList(),
                            selectedValue = selectedMinute,
                            reducedMotion = reducedMotion,
                            modifier = Modifier.weight(1f),
                            onValueSelected = { selectedMinute = it }
                        )
                        if (!is24Hour) {
                            PeriodSelector(
                                isPm = isPm,
                                onSelect = { isPm = it }
                            )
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
                        Spacer(Modifier.width(6.dp))
                        Button(
                            onClick = { onConfirm(selectedTime) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.brandPrimary,
                                contentColor = colors.onBrandPrimary
                            )
                        ) {
                            Text(confirmLabel, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberWheel(
    label: String,
    values: List<Int>,
    selectedValue: Int,
    reducedMotion: Boolean,
    modifier: Modifier,
    onValueSelected: (Int) -> Unit
) {
    val colors = DayloopTheme.colors
    val selectedIndex = values.indexOf(selectedValue).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val itemHeightPx = with(density) { timeWheelItemHeight.toPx() }
    val onValueSelectedState = rememberUpdatedState(onValueSelected)
    val selectedCenter by remember(listState, itemHeightPx, values.size) {
        derivedStateOf {
            val nextRow = if (listState.firstVisibleItemScrollOffset >= itemHeightPx / 2f) 1 else 0
            (listState.firstVisibleItemIndex + nextRow).coerceIn(0, values.lastIndex)
        }
    }

    LaunchedEffect(listState, itemHeightPx, values.size) {
        snapshotFlow {
            val nextRow = if (listState.firstVisibleItemScrollOffset >= itemHeightPx / 2f) 1 else 0
            (listState.firstVisibleItemIndex + nextRow).coerceIn(0, values.lastIndex)
        }
            .distinctUntilChanged()
            .collect { onValueSelectedState.value(values[it]) }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textSecondary
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .height(timeWheelItemHeight * timeWheelVisibleItems)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surfaceSecondary)
        ) {
            items(values.size + 4) { itemIndex ->
                if (itemIndex < 2 || itemIndex >= values.size + 2) {
                    Spacer(Modifier.fillMaxWidth().height(timeWheelItemHeight))
                } else {
                    val valueIndex = itemIndex - 2
                    val value = values[valueIndex]
                    val isSelected = selectedCenter == valueIndex
                    val backgroundColor by animateColorAsState(
                        targetValue = if (isSelected) colors.brandPrimary else Color.Transparent,
                        animationSpec = tween(if (reducedMotion) 0 else 120),
                        label = "${label.lowercase()}_wheel_selection"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(timeWheelItemHeight)
                            .padding(horizontal = 4.dp, vertical = 3.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(backgroundColor)
                            .clickable(
                                role = Role.Button,
                                onClick = {
                                    scope.launch {
                                        if (reducedMotion) {
                                            listState.scrollToItem(valueIndex)
                                        } else {
                                            listState.animateScrollToItem(valueIndex)
                                        }
                                    }
                                }
                            )
                            .semantics {
                                contentDescription = "$label ${formatWheelValue(value)}"
                                selected = isSelected
                                role = Role.Button
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatWheelValue(value),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = if (isSelected) 23.sp else 19.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) colors.onBrandPrimary else colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodSelector(
    isPm: Boolean,
    onSelect: (Boolean) -> Unit
) {
    val colors = DayloopTheme.colors
    Column(
        modifier = Modifier
            .width(58.dp)
            .padding(top = 25.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceSecondary)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf(false, true).forEach { pm ->
            val selected = isPm == pm
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) colors.brandPrimary else Color.Transparent)
                    .clickable(role = Role.RadioButton) { onSelect(pm) }
                    .semantics {
                        contentDescription = if (pm) "PM" else "AM"
                        this.selected = selected
                        role = Role.RadioButton
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (pm) "PM" else "AM",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (selected) colors.onBrandPrimary else colors.textSecondary
                )
            }
        }
    }
}

private fun formatWheelValue(value: Int): String = value.toString().padStart(2, '0')

internal fun displayHourFor(hourOfDay: Int, is24Hour: Boolean): Int =
    if (is24Hour) hourOfDay else (hourOfDay % 12).let { if (it == 0) 12 else it }

internal fun hourOfDayFromSelection(hourValue: Int, isPm: Boolean, is24Hour: Boolean): Int {
    if (is24Hour) return hourValue.coerceIn(0, 23)
    require(hourValue in 1..12)
    return (hourValue % 12) + if (isPm) 12 else 0
}
