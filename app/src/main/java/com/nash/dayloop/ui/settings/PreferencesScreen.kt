package com.nash.dayloop.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nash.dayloop.R
import com.nash.dayloop.data.settings.DateDisplayFormat
import com.nash.dayloop.data.settings.DayloopUserPreferences
import com.nash.dayloop.data.settings.TimeDisplayFormat
import com.nash.dayloop.data.settings.WeekStart
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
import com.nash.dayloop.ui.theme.DAYLOOPTheme
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SamplePreviewDate: LocalDate = LocalDate.of(2026, 12, 29)
private val SamplePreviewTime: LocalTime = LocalTime.of(14, 30)
private val HorizontalDurationMinWidth: Dp = 276.dp
private const val HorizontalDurationMaxFontScale: Float = 1.25f
private const val SaveSuccessBannerDurationMs: Long = 2200L

private val DayloopUserPreferencesSaver = listSaver<DayloopUserPreferences, Any>(
    save = {
        listOf(
            it.weekStart.preferenceValue,
            it.timeFormat.preferenceValue,
            it.dateFormat.preferenceValue,
            it.defaultTaskDurationMinutes
        )
    },
    restore = { values ->
        DayloopUserPreferences(
            weekStart = WeekStart.fromPreference(values.getOrNull(0) as? String),
            timeFormat = TimeDisplayFormat.fromPreference(values.getOrNull(1) as? String),
            dateFormat = DateDisplayFormat.fromPreference(values.getOrNull(2) as? String),
            defaultTaskDurationMinutes = (values.getOrNull(3) as? Int)
                ?.takeIf { it in DayloopUserPreferences.TASK_DURATION_OPTIONS }
                ?: DayloopUserPreferences.DEFAULT_TASK_DURATION_MINUTES
        )
    }
)

@Composable
fun PreferencesScreen(
    preferences: DayloopUserPreferences,
    preferenceError: Boolean,
    onSavePreferences: suspend (DayloopUserPreferences) -> Result<Unit>,
    onBack: () -> Unit,
    topPadding: Dp,
    bottomClearance: Dp,
    modifier: Modifier = Modifier,
    onDirtyStateChange: (Boolean) -> Unit = {},
    pendingExitAction: (() -> Unit)? = null,
    onCancelPendingExit: () -> Unit = {}
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val coroutineScope = rememberCoroutineScope()

    val saveFailedMessage = stringResource(R.string.preferences_save_failed)
    val invalidValuesMessage = stringResource(R.string.preferences_invalid_values)

    var savedSnapshot by rememberSaveable(stateSaver = DayloopUserPreferencesSaver) {
        mutableStateOf(preferences)
    }
    var draftSnapshot by rememberSaveable(stateSaver = DayloopUserPreferencesSaver) {
        mutableStateOf(preferences)
    }
    var saveStatus by remember { mutableStateOf(PreferencesSaveStatus.IDLE) }
    var saveErrorMessage by remember { mutableStateOf<String?>(null) }
    var showDiscardForBack by remember { mutableStateOf(false) }

    val state = PreferencesDraftState(
        saved = savedSnapshot,
        draft = draftSnapshot,
        status = saveStatus,
        errorMessage = saveErrorMessage
    )

    fun applyTransition(next: PreferencesDraftState) {
        savedSnapshot = next.saved
        draftSnapshot = next.draft
        saveStatus = next.status
        saveErrorMessage = next.errorMessage
    }

    // Keep baseline synced when DataStore emits updates and the user has no unsaved edits.
    LaunchedEffect(preferences) {
        val synced = state.syncSaved(preferences)
        applyTransition(synced)
    }

    // Notify parent shell so bottom-bar tab switches can trigger the discard guard.
    LaunchedEffect(state.hasUnsavedChanges) {
        onDirtyStateChange(state.hasUnsavedChanges)
    }
    DisposableEffect(Unit) {
        onDispose { onDirtyStateChange(false) }
    }

    // Auto-clear the brief confirmation message after saving.
    LaunchedEffect(state.status) {
        if (state.status == PreferencesSaveStatus.SUCCESS) {
            delay(SaveSuccessBannerDurationMs)
            applyTransition(state.clearFeedback())
        }
    }

    fun requestBackExit() {
        if (state.isSaving) return
        if (state.hasUnsavedChanges) {
            showDiscardForBack = true
        } else {
            onBack()
        }
    }

    fun saveChanges() {
        if (!state.canSave) return
        if (!state.isDraftValid) {
            applyTransition(state.onSaveFailed(invalidValuesMessage))
            return
        }
        val submitted = state.draft
        applyTransition(state.beginSave())
        coroutineScope.launch {
            val result = onSavePreferences(submitted)
            if (result.isSuccess) {
                savedSnapshot = submitted
                draftSnapshot = submitted
                saveStatus = PreferencesSaveStatus.SUCCESS
                saveErrorMessage = null
            } else {
                saveStatus = PreferencesSaveStatus.ERROR
                saveErrorMessage = saveFailedMessage
            }
        }
    }

    BackHandler(enabled = true) {
        requestBackExit()
    }

    val isExternalDiscardVisible = pendingExitAction != null
    val isDiscardDialogVisible = showDiscardForBack || isExternalDiscardVisible

    if (isDiscardDialogVisible) {
        DiscardChangesDialog(
            onKeepEditing = {
                showDiscardForBack = false
                if (isExternalDiscardVisible) onCancelPendingExit()
            },
            onDiscard = {
                val exitAction = pendingExitAction ?: onBack
                showDiscardForBack = false
                applyTransition(state.discardChanges())
                onDirtyStateChange(false)
                exitAction()
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = topPadding + 6.dp, bottom = 24.dp)
                .padding(horizontal = 20.dp)
        ) {
            PreferencesHeader(
                onBack = ::requestBackExit,
                enabled = !state.isSaving
            )

            Spacer(modifier = Modifier.height(26.dp))

            // CALENDAR
            PreferenceSectionLabel(text = stringResource(R.string.settings_preferences_calendar))
            Spacer(modifier = Modifier.height(14.dp))

            PreferenceRowHeader(
                title = stringResource(R.string.preferences_start_of_week),
                subtitle = stringResource(R.string.preferences_start_of_week_hint)
            )
            Spacer(modifier = Modifier.height(10.dp))
            DayloopSegmentedControl(
                options = WeekStart.entries,
                selectedOption = state.draft.weekStart,
                label = { start ->
                    when (start) {
                        WeekStart.MONDAY -> stringResource(R.string.settings_week_start_monday)
                        WeekStart.SUNDAY -> stringResource(R.string.settings_week_start_sunday)
                    }
                },
                enabled = !state.isSaving,
                reducedMotion = reducedMotion,
                onOptionSelected = { selected ->
                    applyTransition(state.updateDraft { it.copy(weekStart = selected) })
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(thickness = 1.dp, color = colors.divider)
            Spacer(modifier = Modifier.height(24.dp))

            // DATE & TIME
            PreferenceSectionLabel(text = stringResource(R.string.settings_preferences_date_time))
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_time_format),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                AnimatedContent(
                    targetState = DayloopDateTimeFormatter.formatTime(
                        time = SamplePreviewTime,
                        format = state.draft.timeFormat
                    ),
                    transitionSpec = {
                        fadeIn(DayloopMotion.fastSpec(reducedMotion)) togetherWith
                            fadeOut(DayloopMotion.fastSpec(reducedMotion))
                    },
                    label = "time_format_preview"
                ) { preview ->
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textSecondary,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            DayloopSegmentedControl(
                options = TimeDisplayFormat.entries,
                selectedOption = state.draft.timeFormat,
                label = { format ->
                    when (format) {
                        TimeDisplayFormat.TWELVE_HOUR ->
                            stringResource(R.string.settings_time_format_12_hour)
                        TimeDisplayFormat.TWENTY_FOUR_HOUR ->
                            stringResource(R.string.settings_time_format_24_hour)
                    }
                },
                enabled = !state.isSaving,
                reducedMotion = reducedMotion,
                onOptionSelected = { selected ->
                    applyTransition(state.updateDraft { it.copy(timeFormat = selected) })
                }
            )

            Spacer(modifier = Modifier.height(18.dp))

            DateFormatDropdownRow(
                selectedFormat = state.draft.dateFormat,
                enabled = !state.isSaving,
                reducedMotion = reducedMotion,
                onFormatSelected = { selected ->
                    applyTransition(state.updateDraft { it.copy(dateFormat = selected) })
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(thickness = 1.dp, color = colors.divider)
            Spacer(modifier = Modifier.height(24.dp))

            // TASK DEFAULTS
            PreferenceSectionLabel(text = stringResource(R.string.settings_preferences_task_defaults))
            Spacer(modifier = Modifier.height(14.dp))

            PreferenceRowHeader(
                title = stringResource(R.string.preferences_duration_title),
                subtitle = stringResource(R.string.preferences_duration_hint)
            )
            Spacer(modifier = Modifier.height(10.dp))

            DefaultTaskDurationSelector(
                selectedMinutes = state.draft.defaultTaskDurationMinutes,
                enabled = !state.isSaving,
                reducedMotion = reducedMotion,
                onDurationSelected = { minutes ->
                    applyTransition(
                        state.updateDraft { it.copy(defaultTaskDurationMinutes = minutes) }
                    )
                }
            )

            if (preferenceError && state.status != PreferencesSaveStatus.ERROR) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.settings_preferences_storage_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.priorityUrgentContent
                )
            }
        }

        PreferencesSaveFooter(
            state = state,
            reducedMotion = reducedMotion,
            bottomClearance = bottomClearance,
            onSaveClick = ::saveChanges
        )
    }
}

@Composable
private fun PreferencesSaveFooter(
    state: PreferencesDraftState,
    reducedMotion: Boolean,
    bottomClearance: Dp,
    onSaveClick: () -> Unit
) {
    val colors = DayloopTheme.colors
    val hasChanges = state.hasUnsavedChanges
    val isSaving = state.isSaving
    val activeBg = colors.brandPrimary
    val activeFg = if (colors.isDark) colors.background else Color.White

    val containerColor by animateColorAsState(
        targetValue = when {
            isSaving -> activeBg.copy(alpha = 0.85f)
            hasChanges -> activeBg
            else -> colors.surfaceSecondary
        },
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "save_button_container"
    )
    val contentColor by animateColorAsState(
        targetValue = if (hasChanges || isSaving) activeFg else colors.textSecondary,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "save_button_content"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = colors.divider.copy(alpha = 0.85f)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = bottomClearance.coerceAtLeast(16.dp)),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = state.status == PreferencesSaveStatus.SUCCESS,
                enter = fadeIn(DayloopMotion.fastSpec(reducedMotion)) +
                    expandVertically(DayloopMotion.fastSpec(reducedMotion)),
                exit = fadeOut(DayloopMotion.fastSpec(reducedMotion)) +
                    shrinkVertically(DayloopMotion.fastSpec(reducedMotion))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = DayloopIcons.Check,
                        contentDescription = null,
                        tint = colors.brandPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.preferences_saved_confirmation),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = colors.brandPrimaryText
                    )
                }
            }

            AnimatedVisibility(
                visible = state.status == PreferencesSaveStatus.ERROR && state.errorMessage != null,
                enter = fadeIn(DayloopMotion.fastSpec(reducedMotion)) +
                    expandVertically(DayloopMotion.fastSpec(reducedMotion)),
                exit = fadeOut(DayloopMotion.fastSpec(reducedMotion)) +
                    shrinkVertically(DayloopMotion.fastSpec(reducedMotion))
            ) {
                Text(
                    text = state.errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.priorityUrgentContent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = onSaveClick,
                enabled = state.canSave,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                    disabledContainerColor = containerColor,
                    disabledContentColor = contentColor
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                    disabledElevation = 0.dp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = contentColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.preferences_saving),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                } else {
                    Text(
                        text = if (hasChanges) {
                            stringResource(R.string.preferences_save_changes)
                        } else {
                            stringResource(R.string.preferences_no_changes)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (hasChanges) FontWeight.SemiBold else FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscardChangesDialog(
    onKeepEditing: () -> Unit,
    onDiscard: () -> Unit
) {
    val colors = DayloopTheme.colors
    AlertDialog(
        onDismissRequest = onKeepEditing,
        shape = RoundedCornerShape(22.dp),
        containerColor = colors.surfacePrimary,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.preferences_discard_title),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold
                )
            )
        },
        text = {
            Text(
                text = stringResource(R.string.preferences_discard_message),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        dismissButton = {
            TextButton(onClick = onKeepEditing) {
                Text(
                    text = stringResource(R.string.preferences_keep_editing),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = colors.textSecondary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDiscard) {
                Text(
                    text = stringResource(R.string.preferences_discard_action),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.priorityUrgentContent
                )
            }
        }
    )
}

@Composable
private fun PreferencesHeader(
    onBack: () -> Unit,
    enabled: Boolean = true
) {
    val colors = DayloopTheme.colors
    val backDescription = stringResource(R.string.preferences_back_accessibility)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val backAlpha by animateFloatAsState(
        targetValue = when {
            !enabled -> 0.45f
            isPressed -> 0.6f
            else -> 1f
        },
        animationSpec = DayloopMotion.fastSpec(rememberReducedMotion()),
        label = "preferences_back_alpha"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .offset(x = (-8).dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = colors.brandPrimary),
                    role = Role.Button,
                    onClick = onBack
                )
                .semantics { contentDescription = backDescription }
                .heightIn(min = 48.dp)
                .padding(start = 4.dp, end = 12.dp)
                .graphicsLayer { alpha = backAlpha },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = DayloopIcons.ChevronLeft,
                contentDescription = null,
                tint = colors.brandPrimaryText,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = colors.brandPrimaryText
            )
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surfaceSecondary
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = RoundedCornerShape(13.dp),
                    color = colors.surfaceTinted
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = DayloopIcons.CalendarSmall,
                            contentDescription = null,
                            tint = colors.brandPrimaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = stringResource(R.string.settings_preferences),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.preferences_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun PreferenceSectionLabel(text: String) {
    val colors = DayloopTheme.colors
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = colors.textPrimary,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun PreferenceRowHeader(
    title: String,
    subtitle: String? = null
) {
    val colors = DayloopTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Medium
            ),
            color = colors.textPrimary
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun <T> DayloopSegmentedControl(
    options: List<T>,
    selectedOption: T,
    label: @Composable (T) -> String,
    reducedMotion: Boolean,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    useTabularNumbers: Boolean = false
) {
    val colors = DayloopTheme.colors
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
    val activeBg = if (enabled) colors.brandPrimary else colors.brandPrimary.copy(alpha = 0.55f)
    val activeFg = if (colors.isDark) colors.background else Color.White

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceSecondary)
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val segmentWidth = maxWidth / options.size.coerceAtLeast(1)
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = DayloopMotion.spec(
                durationMillis = DayloopMotion.MediumDuration,
                reducedMotion = reducedMotion
            ),
            label = "segmented_control_indicator_offset"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .height(42.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(activeBg)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) activeFg else colors.textSecondary,
                    animationSpec = DayloopMotion.fastSpec(reducedMotion),
                    label = "segmented_control_text_color"
                )
                val pressAlpha by animateFloatAsState(
                    targetValue = if (isPressed && !isSelected) 0.65f else 1f,
                    animationSpec = DayloopMotion.fastSpec(reducedMotion),
                    label = "segmented_control_press_alpha"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(
                            enabled = enabled,
                            interactionSource = interactionSource,
                            indication = ripple(
                                bounded = true,
                                color = if (isSelected) activeFg else colors.brandPrimary
                            ),
                            role = Role.RadioButton,
                            onClick = { onOptionSelected(option) }
                        )
                        .semantics { selected = isSelected }
                        .graphicsLayer { alpha = pressAlpha },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            fontFeatureSettings = if (useTabularNumbers) "tnum" else null
                        ),
                        color = textColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

@Composable
private fun DateFormatDropdownRow(
    selectedFormat: DateDisplayFormat,
    enabled: Boolean,
    reducedMotion: Boolean,
    onFormatSelected: (DateDisplayFormat) -> Unit
) {
    val colors = DayloopTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "date_format_chevron_rotation"
    )
    val selectedLabel = dateFormatLabel(selectedFormat)
    val selectedPreview = remember(selectedFormat) {
        DayloopDateTimeFormatter.formatDate(SamplePreviewDate, selectedFormat)
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(
                    enabled = enabled,
                    role = Role.DropdownList,
                    onClick = { expanded = true }
                )
                .heightIn(min = 56.dp)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.settings_date_format),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = colors.textPrimary,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = selectedLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = selectedPreview,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textSecondary,
                        maxLines = 1
                    )
                }

                Icon(
                    imageVector = DayloopIcons.ChevronDown,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(14.dp),
            containerColor = colors.surfacePrimary,
            border = BorderStroke(1.dp, colors.borderSubtle),
            tonalElevation = 0.dp,
            shadowElevation = if (colors.isDark) 8.dp else 4.dp
        ) {
            DateDisplayFormat.entries.forEach { format ->
                val isSelected = format == selectedFormat
                val label = dateFormatLabel(format)
                val preview = remember(format) {
                    DayloopDateTimeFormatter.formatDate(SamplePreviewDate, format)
                }
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) {
                                            FontWeight.SemiBold
                                        } else {
                                            FontWeight.Medium
                                        },
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isSelected) {
                                        colors.brandPrimaryText
                                    } else {
                                        colors.textPrimary
                                    }
                                )
                                Text(
                                    text = preview,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.textSecondary
                                )
                            }
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(18.dp))
                                Icon(
                                    imageVector = DayloopIcons.Check,
                                    contentDescription = null,
                                    tint = colors.brandPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        onFormatSelected(format)
                    },
                    modifier = Modifier.background(
                        if (isSelected) colors.surfaceTinted.copy(alpha = 0.55f) else Color.Transparent
                    )
                )
            }
        }
    }
}

@Composable
private fun DefaultTaskDurationSelector(
    selectedMinutes: Int,
    enabled: Boolean,
    reducedMotion: Boolean,
    onDurationSelected: (Int) -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val fitsHorizontally =
            maxWidth >= HorizontalDurationMinWidth && fontScale <= HorizontalDurationMaxFontScale
        if (fitsHorizontally) {
            DayloopSegmentedControl(
                options = DayloopUserPreferences.TASK_DURATION_OPTIONS,
                selectedOption = selectedMinutes,
                label = { minutes ->
                    stringResource(R.string.preferences_duration_short, minutes)
                },
                enabled = enabled,
                reducedMotion = reducedMotion,
                useTabularNumbers = true,
                onOptionSelected = onDurationSelected
            )
        } else {
            DurationDropdownRow(
                selectedMinutes = selectedMinutes,
                enabled = enabled,
                reducedMotion = reducedMotion,
                onDurationSelected = onDurationSelected
            )
        }
    }
}

@Composable
private fun DurationDropdownRow(
    selectedMinutes: Int,
    enabled: Boolean,
    reducedMotion: Boolean,
    onDurationSelected: (Int) -> Unit
) {
    val colors = DayloopTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "duration_dropdown_chevron"
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    enabled = enabled,
                    role = Role.DropdownList
                ) { expanded = true },
            shape = RoundedCornerShape(12.dp),
            color = colors.surfaceSecondary
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_duration_minutes, selectedMinutes),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.brandPrimaryText
                )
                Icon(
                    imageVector = DayloopIcons.ChevronDown,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(14.dp),
            containerColor = colors.surfacePrimary,
            border = BorderStroke(1.dp, colors.borderSubtle),
            tonalElevation = 0.dp,
            shadowElevation = if (colors.isDark) 8.dp else 4.dp
        ) {
            DayloopUserPreferences.TASK_DURATION_OPTIONS.forEach { minutes ->
                val isSelected = minutes == selectedMinutes
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_duration_minutes, minutes),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isSelected) colors.brandPrimaryText else colors.textPrimary
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(18.dp))
                                Icon(
                                    imageVector = DayloopIcons.Check,
                                    contentDescription = null,
                                    tint = colors.brandPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        onDurationSelected(minutes)
                    },
                    modifier = Modifier.background(
                        if (isSelected) colors.surfaceTinted.copy(alpha = 0.55f) else Color.Transparent
                    )
                )
            }
        }
    }
}

@Composable
private fun dateFormatLabel(format: DateDisplayFormat): String = when (format) {
    DateDisplayFormat.DAY_MONTH_YEAR -> stringResource(R.string.settings_date_format_dmy)
    DateDisplayFormat.MONTH_DAY_YEAR -> stringResource(R.string.settings_date_format_mdy)
    DateDisplayFormat.YEAR_MONTH_DAY -> stringResource(R.string.settings_date_format_ymd)
}

@Preview(name = "Preferences (Light)", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun PreferencesScreenLightPreview() {
    DAYLOOPTheme(darkTheme = false) {
        Surface(color = DayloopTheme.colors.background) {
            PreferencesScreen(
                preferences = DayloopUserPreferences.DEFAULT,
                preferenceError = false,
                onSavePreferences = { Result.success(Unit) },
                onBack = {},
                topPadding = 24.dp,
                bottomClearance = 108.dp
            )
        }
    }
}

@Preview(name = "Preferences (Dark)", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun PreferencesScreenDarkPreview() {
    DAYLOOPTheme(darkTheme = true) {
        Surface(color = DayloopTheme.colors.background) {
            PreferencesScreen(
                preferences = DayloopUserPreferences(
                    weekStart = WeekStart.MONDAY,
                    timeFormat = TimeDisplayFormat.TWENTY_FOUR_HOUR,
                    dateFormat = DateDisplayFormat.YEAR_MONTH_DAY,
                    defaultTaskDurationMinutes = 45
                ),
                preferenceError = false,
                onSavePreferences = { Result.success(Unit) },
                onBack = {},
                topPadding = 24.dp,
                bottomClearance = 108.dp
            )
        }
    }
}

@Preview(name = "Preferences (Compact 320dp)", widthDp = 320, heightDp = 700, showBackground = true)
@Composable
private fun PreferencesScreenCompactPreview() {
    DAYLOOPTheme(darkTheme = false) {
        Surface(color = DayloopTheme.colors.background) {
            PreferencesScreen(
                preferences = DayloopUserPreferences.DEFAULT,
                preferenceError = false,
                onSavePreferences = { Result.success(Unit) },
                onBack = {},
                topPadding = 16.dp,
                bottomClearance = 96.dp
            )
        }
    }
}
