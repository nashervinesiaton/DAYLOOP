package com.nash.dayloop.ui.tasks

import android.util.Log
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.components.DayloopDatePickerDialog
import com.nash.dayloop.ui.components.DayloopTimePickerDialog
import com.nash.dayloop.ui.model.DefaultTaskCategories
import com.nash.dayloop.ui.model.DeadlineAlertPreference
import com.nash.dayloop.ui.model.FlowEnergy
import com.nash.dayloop.ui.model.SubtaskItem
import com.nash.dayloop.ui.model.TaskFlexibility
import com.nash.dayloop.ui.model.TaskItem
import com.nash.dayloop.ui.model.TaskPriority
import com.nash.dayloop.ui.model.TaskStatus
import com.nash.dayloop.data.reminders.ReminderScheduler
import com.nash.dayloop.data.reminders.TaskReminderDraft
import com.nash.dayloop.data.reminders.TaskReminderInput
import com.nash.dayloop.data.reminders.TaskReminderSaveResult
import com.nash.dayloop.data.reminders.TaskReminderTime
import com.nash.dayloop.data.reminders.TaskReminderType
import com.nash.dayloop.data.reminders.toDraft
import com.nash.dayloop.notifications.NotificationPermissionManager
import com.nash.dayloop.notifications.NotificationPermissionStatus
import com.nash.dayloop.ui.theme.DAYLOOPTheme
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.ForestGreen
import com.nash.dayloop.ui.theme.PineGreen
import com.nash.dayloop.ui.theme.rememberReducedMotion
import com.nash.dayloop.ui.preferences.DayloopDateTimeFormatter
import com.nash.dayloop.ui.preferences.LocalDayloopUserPreferences
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

private enum class DatePickerTarget { PLANNED, DEADLINE, REMINDER }
private enum class TimePickerTarget { SCHEDULED, REMINDER }
private val DurationPresets = listOf(5, 15, 30, 45, 60)
private const val TASK_EDITOR_TAG = "DayloopTaskEditor"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    existingTask: TaskItem?,
    onSave: suspend (TaskItem, List<TaskReminderDraft>) -> TaskReminderSaveResult,
    onDismiss: () -> Unit,
    onLoadReminders: suspend (String) -> List<TaskReminderInput> = { emptyList() },
    onTaskSaved: (isEditing: Boolean) -> Unit = {}
) {
    val colors = DayloopTheme.colors
    val context = LocalContext.current
    val userPreferences = LocalDayloopUserPreferences.current
    var isSaving by remember { mutableStateOf(false) }
    var saveSucceeded by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            target != SheetValue.Hidden || !isSaving || saveSucceeded
        }
    )
    val scope = rememberCoroutineScope()
    var activeDatePicker by remember { mutableStateOf<DatePickerTarget?>(null) }
    var activeTimePicker by remember { mutableStateOf<TimePickerTarget?>(null) }
    var reminderTypeDialog by remember { mutableStateOf(false) }
    var editingReminderId by remember { mutableStateOf<String?>(null) }
    var customReminderId by remember { mutableStateOf<String?>(null) }
    var customReminderDate by remember { mutableStateOf<LocalDate?>(null) }

    // Planned date and deadline remain strictly independent state fields.
    var plannedDate by remember(existingTask?.id) { mutableStateOf(existingTask?.plannedDate) }
    var deadline by remember(existingTask?.id) { mutableStateOf(existingTask?.deadline) }
    var deadlineAlertPreference by remember(existingTask?.id) {
        mutableStateOf(existingTask?.deadlineAlertPreference ?: DeadlineAlertPreference.NONE)
    }
    var scheduledTime by remember(existingTask?.id) { mutableStateOf(existingTask?.scheduledTime) }
    var reminders by remember(existingTask?.id) { mutableStateOf(emptyList<TaskReminderDraft>()) }

    LaunchedEffect(existingTask?.id) {
        reminders = existingTask?.let { task ->
            onLoadReminders(task.id).map(TaskReminderInput::toDraft)
        }.orEmpty()
    }

    fun applyReminderType(type: TaskReminderType) {
        val reminderId = editingReminderId ?: UUID.randomUUID().toString()
        if (type == TaskReminderType.CUSTOM) {
            customReminderId = reminderId
            reminderTypeDialog = false
            activeDatePicker = DatePickerTarget.REMINDER
            return
        }
        val createdAt = reminders.firstOrNull { it.id == reminderId }?.createdAtEpochMillis
            ?: System.currentTimeMillis()
        val next = TaskReminderDraft(
            id = reminderId,
            type = type,
            createdAtEpochMillis = createdAt
        )
        reminders = if (editingReminderId == null) {
            reminders + next
        } else {
            reminders.map { if (it.id == reminderId) next else it }
        }
        editingReminderId = null
        reminderTypeDialog = false
    }

    fun showCustomReminderTimePicker(date: LocalDate, reminderId: String) {
        customReminderDate = date
        customReminderId = reminderId
        activeTimePicker = TimePickerTarget.REMINDER
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!isSaving) onDismiss()
        },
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
        TaskEditorContent(
            existingTask = existingTask,
            isSaving = isSaving,
            onSavingChange = { isSaving = it },
            defaultDurationMinutes = userPreferences.defaultTaskDurationMinutes,
            plannedDate = plannedDate,
            deadline = deadline,
            deadlineAlertPreference = deadlineAlertPreference,
            onDeadlineAlertPreferenceChange = { deadlineAlertPreference = it },
            scheduledTime = scheduledTime,
            reminders = reminders,
            notificationsEnabled = NotificationPermissionManager.status(context) ==
                NotificationPermissionStatus.ENABLED,
            onPickPlannedDate = { activeDatePicker = DatePickerTarget.PLANNED },
            onClearPlannedDate = { plannedDate = null },
            onPickScheduledTime = {
                activeTimePicker = TimePickerTarget.SCHEDULED
            },
            onClearScheduledTime = { scheduledTime = null },
            onPickDeadline = { activeDatePicker = DatePickerTarget.DEADLINE },
            onClearDeadline = { deadline = null },
            onAddReminder = {
                editingReminderId = null
                reminderTypeDialog = true
            },
            onEditReminder = { reminder ->
                editingReminderId = reminder.id
                reminderTypeDialog = true
            },
            onRemoveReminder = { reminderId ->
                reminders = reminders.filterNot { it.id == reminderId }
            },
            onSave = onSave,
            onSaveComplete = {
                saveSucceeded = true
                scope.launch {
                    sheetState.hide()
                    onTaskSaved(existingTask != null)
                    onDismiss()
                }
            },
            onOpenExactAlarmSettings = {
                context.startActivity(ReminderScheduler.exactAlarmSettingsIntent(context))
            },
            onOpenNotificationSettings = {
                NotificationPermissionManager.openAppNotificationSettings(context)
            },
            onCancel = {
                if (!isSaving) {
                    scope.launch {
                        sheetState.hide()
                        onDismiss()
                    }
                }
            }
        )
    }

    activeDatePicker?.let { target ->
        val initialDate = when (target) {
            DatePickerTarget.PLANNED -> plannedDate
            DatePickerTarget.DEADLINE -> deadline
            DatePickerTarget.REMINDER -> customReminderId
                ?.let { id -> reminders.firstOrNull { it.id == id }?.customAtEpochMillis }
                ?.let { java.time.Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }
                ?: LocalDate.now()
        }
        DayloopDatePickerDialog(
            title = when (target) {
                DatePickerTarget.PLANNED -> "Planned date"
                DatePickerTarget.DEADLINE -> "Deadline"
                DatePickerTarget.REMINDER -> "Reminder date"
            },
            selectedDate = initialDate,
            confirmLabel = if (target == DatePickerTarget.REMINDER) "Choose time" else "Set date",
            onConfirm = { pickedDate ->
                when (target) {
                    DatePickerTarget.PLANNED -> plannedDate = pickedDate
                    DatePickerTarget.DEADLINE -> deadline = pickedDate
                    DatePickerTarget.REMINDER -> pickedDate?.let { date ->
                        showCustomReminderTimePicker(date, requireNotNull(customReminderId))
                    }
                }
                activeDatePicker = null
            },
            onDismiss = {
                activeDatePicker = null
                if (target == DatePickerTarget.REMINDER) {
                    customReminderId = null
                    customReminderDate = null
                    editingReminderId = null
                }
            }
        )
    }

    activeTimePicker?.let { target ->
        val initialTime = when (target) {
            TimePickerTarget.SCHEDULED -> scheduledTime
                ?: LocalTime.now().withSecond(0).withNano(0)
            TimePickerTarget.REMINDER -> customReminderId
                ?.let { id -> reminders.firstOrNull { it.id == id }?.customAtEpochMillis }
                ?.let { java.time.Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime() }
                ?: LocalTime.now().withSecond(0).withNano(0)
        }
        DayloopTimePickerDialog(
            title = if (target == TimePickerTarget.SCHEDULED) "Scheduled time" else "Reminder time",
            initialTime = initialTime,
            is24Hour = userPreferences.timeFormat.is24Hour,
            confirmLabel = if (target == TimePickerTarget.REMINDER) "Set reminder" else "Set time",
            onConfirm = { pickedTime ->
                when (target) {
                    TimePickerTarget.SCHEDULED -> scheduledTime = pickedTime
                    TimePickerTarget.REMINDER -> {
                        val reminderId = requireNotNull(customReminderId)
                        val date = requireNotNull(customReminderDate)
                        val reminderAt = date.atTime(pickedTime).atZone(ZoneId.systemDefault())
                            .toInstant().toEpochMilli()
                        val next = TaskReminderDraft(
                            id = reminderId,
                            type = TaskReminderType.CUSTOM,
                            customAtEpochMillis = reminderAt,
                            createdAtEpochMillis = reminders.firstOrNull { it.id == reminderId }
                                ?.createdAtEpochMillis ?: System.currentTimeMillis()
                        )
                        reminders = if (reminders.any { it.id == reminderId }) {
                            reminders.map { if (it.id == reminderId) next else it }
                        } else {
                            reminders + next
                        }
                        customReminderId = null
                        customReminderDate = null
                        editingReminderId = null
                    }
                }
                activeTimePicker = null
            },
            onDismiss = {
                activeTimePicker = null
                if (target == TimePickerTarget.REMINDER) {
                    customReminderId = null
                    customReminderDate = null
                    editingReminderId = null
                }
            }
        )
    }

    if (reminderTypeDialog) {
        AlertDialog(
            onDismissRequest = {
                reminderTypeDialog = false
                editingReminderId = null
            },
            title = { Text(if (editingReminderId == null) "Add a reminder" else "Change reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TaskReminderType.entries.forEach { type ->
                        TextButton(
                            onClick = { applyReminderType(type) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                type.label,
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = {
                    reminderTypeDialog = false
                    editingReminderId = null
                }) { Text("Cancel") }
            },
            containerColor = colors.surfacePrimary
        )
    }
}

@Composable
internal fun TaskEditorContent(
    existingTask: TaskItem?,
    isSaving: Boolean,
    onSavingChange: (Boolean) -> Unit,
    defaultDurationMinutes: Int = 30,
    plannedDate: LocalDate?,
    deadline: LocalDate?,
    deadlineAlertPreference: DeadlineAlertPreference,
    onDeadlineAlertPreferenceChange: (DeadlineAlertPreference) -> Unit,
    onPickPlannedDate: () -> Unit,
    onClearPlannedDate: () -> Unit,
    scheduledTime: LocalTime?,
    reminders: List<TaskReminderDraft>,
    notificationsEnabled: Boolean,
    onPickScheduledTime: () -> Unit,
    onClearScheduledTime: () -> Unit,
    onPickDeadline: () -> Unit,
    onClearDeadline: () -> Unit,
    onAddReminder: () -> Unit,
    onEditReminder: (TaskReminderDraft) -> Unit,
    onRemoveReminder: (String) -> Unit,
    onSave: suspend (TaskItem, List<TaskReminderDraft>) -> TaskReminderSaveResult,
    onSaveComplete: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()
    val isEditing = existingTask != null

    var title by remember(existingTask?.id) { mutableStateOf(existingTask?.title ?: "") }
    var description by remember(existingTask?.id) { mutableStateOf(existingTask?.description ?: "") }
    var category by remember(existingTask?.id) { mutableStateOf(existingTask?.category ?: "Work") }
    var priority by remember(existingTask?.id) { mutableStateOf(existingTask?.priority ?: TaskPriority.MEDIUM) }
    var status by remember(existingTask?.id) { mutableStateOf(existingTask?.status ?: TaskStatus.TODO) }
    var durationMinutes by remember(existingTask?.id) {
        mutableIntStateOf(existingTask?.durationMinutes ?: defaultDurationMinutes)
    }
    var isCustomDuration by remember(existingTask?.id) {
        mutableStateOf((existingTask?.durationMinutes ?: defaultDurationMinutes) !in DurationPresets)
    }
    var customDurationText by remember(existingTask?.id) {
        mutableStateOf((existingTask?.durationMinutes ?: defaultDurationMinutes).toString())
    }
    var energy by remember(existingTask?.id) { mutableStateOf(existingTask?.energy ?: FlowEnergy.MEDIUM) }
    var flexibility by remember(existingTask?.id) { mutableStateOf(existingTask?.flexibility ?: TaskFlexibility.FLEXIBLE) }
    var subtasks by remember(existingTask?.id) { mutableStateOf(existingTask?.subtasks ?: emptyList()) }
    var newSubtaskTitle by remember { mutableStateOf("") }
    var showTitleError by remember { mutableStateOf(false) }
    var titleFocused by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var showExactAlarmDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val formScrollState = rememberScrollState()
    val submissionInProgress = remember { AtomicBoolean(false) }
    val editorTaskId = remember { existingTask?.id ?: UUID.randomUUID().toString() }

    // Subtle entrance animation when form first opens (with Preview support)
    val isPreview = LocalInspectionMode.current
    var contentVisible by remember { mutableStateOf(isPreview) }
    LaunchedEffect(Unit) { contentVisible = true }

    val contentAlpha by animateFloatAsState(
        targetValue = if (contentVisible) 1f else 0f,
        animationSpec = DayloopMotion.entranceSpec(durationMillis = 220, reducedMotion = reducedMotion),
        label = "editor_entrance_alpha"
    )
    val contentOffsetY by animateDpAsState(
        targetValue = if (contentVisible) 0.dp else 8.dp,
        animationSpec = DayloopMotion.entranceSpec(durationMillis = 240, reducedMotion = reducedMotion),
        label = "editor_entrance_offset"
    )
    val titleBorderColor by animateColorAsState(
        targetValue = when {
            showTitleError -> colors.priorityUrgent
            titleFocused -> colors.brandPrimary
            else -> colors.borderSubtle.copy(alpha = 0.72f)
        },
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "task_title_border"
    )

    fun submitTask() {
        if (!submissionInProgress.compareAndSet(false, true)) return
        val trimmedTitle = title.trim()
        saveError = null
        if (trimmedTitle.isEmpty()) {
            showTitleError = true
            scope.launch { formScrollState.animateScrollTo(0) }
            submissionInProgress.set(false)
            return
        }
        val safeDuration = durationMinutes.coerceIn(1, 480)
        val task = TaskItem(
            id = editorTaskId,
            title = trimmedTitle,
            description = description.trim(),
            category = category.trim().ifEmpty { "General" },
            durationMinutes = safeDuration,
            priority = priority,
            status = status,
            plannedDate = plannedDate,
            scheduledTime = scheduledTime,
            deadline = deadline,
            deadlineAlertPreference = deadlineAlertPreference,
            energy = energy,
            flexibility = flexibility,
            subtasks = subtasks
        )
        onSavingChange(true)
        scope.launch {
            var canSubmitAgain = true
            try {
                when (val result = onSave(
                    task,
                    if (task.status == TaskStatus.COMPLETED) emptyList() else reminders
                )) {
                    TaskReminderSaveResult.Saved -> {
                        canSubmitAgain = false
                        onSaveComplete()
                    }
                    TaskReminderSaveResult.ExactAlarmPermissionRequired -> showExactAlarmDialog = true
                    is TaskReminderSaveResult.Invalid -> saveError = result.message
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e(TASK_EDITOR_TAG, "Unable to save task and reminders", exception)
                saveError = "Task could not be saved. Your changes are still here. Please try again."
            } finally {
                if (canSubmitAgain) {
                    onSavingChange(false)
                    submissionInProgress.set(false)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .offset(y = contentOffsetY)
            .graphicsLayer { alpha = contentAlpha }
    ) {
        // Quiet top header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isEditing) "Edit task" else "New task",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = colors.textPrimary
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceSecondary)
                    .clickable(enabled = !isSaving, onClick = onCancel)
                    .semantics { contentDescription = "Close editor" },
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

        // Scrollable editorial composition body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(formScrollState)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // A single focused writing surface anchors the rest of the task details.
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(
                        topStart = 24.dp,
                        topEnd = 24.dp,
                        bottomEnd = 10.dp,
                        bottomStart = 24.dp
                    ),
                    color = colors.surfaceSecondary,
                    border = BorderStroke(1.dp, titleBorderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Task title",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.textSecondary
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (title.isEmpty()) {
                                Text(
                                    text = "What needs to get done?",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 28.sp,
                                        lineHeight = 33.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = colors.textSecondary.copy(alpha = 0.65f)
                                )
                            }
                            BasicTextField(
                                value = title,
                                onValueChange = {
                                    title = it
                                    if (showTitleError && it.isNotBlank()) showTitleError = false
                                },
                                textStyle = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 28.sp,
                                    lineHeight = 33.sp,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                ),
                                cursorBrush = SolidColor(colors.brandPrimary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                minLines = 1,
                                maxLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { titleFocused = it.isFocused }
                            )
                        }

                        AnimatedVisibility(
                            visible = showTitleError,
                            enter = fadeIn(DayloopMotion.fastSpec(reducedMotion)) +
                                expandVertically(DayloopMotion.fastSpec(reducedMotion)),
                            exit = fadeOut(DayloopMotion.fastSpec(reducedMotion)) +
                                shrinkVertically(DayloopMotion.fastSpec(reducedMotion))
                        ) {
                            Text(
                                text = "Task title is required before saving.",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.priorityUrgentContent
                            )
                        }

                        HorizontalDivider(color = colors.divider)

                        Text(
                            text = "Description",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.textSecondary
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (description.isEmpty()) {
                                Text(
                                    text = "Add context, links, or notes…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary.copy(alpha = 0.75f)
                                )
                            }
                            BasicTextField(
                                value = description,
                                onValueChange = { description = it },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = colors.textPrimary
                                ),
                                cursorBrush = SolidColor(colors.brandPrimary),
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Inline category pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val categories = if (category in DefaultTaskCategories || category.isBlank()) {
                        DefaultTaskCategories
                    } else {
                        listOf(category) + DefaultTaskCategories
                    }
                    categories.forEach { cat ->
                        val isSelected = category == cat
                        val bg by animateColorAsState(
                            targetValue = if (isSelected) colors.surfaceTinted else colors.surfaceSecondary,
                            animationSpec = DayloopMotion.fastSpec(reducedMotion),
                            label = "cat_bg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (isSelected) colors.brandPrimaryText else colors.textSecondary,
                            animationSpec = DayloopMotion.fastSpec(reducedMotion),
                            label = "cat_fg"
                        )
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(bg)
                                .clickable { category = cat }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = fg,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.divider)

            // PRIORITY: 4 harmonious animated tiles with distinct priority colors
            EditorSection(label = "Priority", trailingText = priority.label) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskPriority.entries.forEach { option ->
                        val isSelected = priority == option
                        PrioritySelectionTile(
                            priority = option,
                            selected = isSelected,
                            reducedMotion = reducedMotion,
                            onClick = { priority = option },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            EditorSection(
                label = "Dates & time",
                trailingText = "Dates are independent"
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceSecondary,
                    border = BorderStroke(1.dp, colors.borderSubtle.copy(alpha = 0.62f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ScheduleDateTile(
                                label = "Planned date",
                                date = plannedDate,
                                placeholder = "Not set",
                                onClick = onPickPlannedDate,
                                onClear = onClearPlannedDate,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(42.dp)
                                    .background(colors.divider)
                            )
                            ScheduleDateTile(
                                label = "Deadline",
                                date = deadline,
                                placeholder = "None",
                                isOverdue = isDeadlineOverdue(deadline, status == TaskStatus.COMPLETED),
                                onClick = onPickDeadline,
                                onClear = onClearDeadline,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            color = colors.divider
                        )
                        ScheduleTimeTile(
                            time = scheduledTime,
                            onClick = onPickScheduledTime,
                            onClear = onClearScheduledTime,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (plannedDate?.isBefore(LocalDate.now()) == true) {
                    Text(
                        text = "Past planned date",
                        modifier = Modifier.padding(start = 4.dp, top = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                }
            }

            if (deadline != null) {
                EditorSection(
                    label = "Deadline alerts",
                    trailingText = deadlineAlertPreference.label
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        DeadlineAlertPreference.entries.forEach { preference ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(role = Role.RadioButton) {
                                        onDeadlineAlertPreferenceChange(preference)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = deadlineAlertPreference == preference,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = colors.brandPrimary
                                    )
                                )
                                Text(
                                    preference.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }
                        Text(
                            "Separate from task reminders. Uses the scheduled time, or 9:00 AM local time when none is set.",
                            modifier = Modifier.padding(start = 8.dp, top = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            EditorSection(
                label = "Reminders",
                trailingText = if (reminders.isEmpty()) "Optional" else "${reminders.size} set"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (status == TaskStatus.COMPLETED) {
                        Text(
                            "Reopen this task to add reminders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    } else {
                        Text(
                            "Choose when DAYLOOP should remind you.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        if (!notificationsEnabled) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceTinted.copy(alpha = 0.6f)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        "Android notifications are off. Reminders are saved, but won’t appear until notifications are enabled.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                    TextButton(
                                        onClick = onOpenNotificationSettings,
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                                    ) {
                                        Text("Open notification settings", color = colors.brandPrimaryText)
                                    }
                                }
                            }
                        }
                        reminders.forEach { reminder ->
                            ReminderEditorRow(
                                reminder = reminder,
                                plannedDate = plannedDate,
                                scheduledTime = scheduledTime,
                                onEdit = { onEditReminder(reminder) },
                                onRemove = { onRemoveReminder(reminder.id) }
                            )
                        }
                        TextButton(
                            onClick = onAddReminder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Icon(
                                imageVector = DayloopIcons.Plus,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (reminders.isEmpty()) "Add reminder" else "Add another reminder",
                                color = colors.brandPrimaryText
                            )
                        }
                    }
                }
            }

            // DURATION: 5m, 15m, 30m, 45m, 60m + Custom stepper
            EditorSection(
                label = "Duration",
                trailingText = "$durationMinutes min"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DurationPresets.forEach { minutes ->
                            val isSelected = !isCustomDuration && durationMinutes == minutes
                            CompactChoicePill(
                                label = "${minutes}m",
                                selected = isSelected,
                                reducedMotion = reducedMotion,
                                onClick = {
                                    isCustomDuration = false
                                    durationMinutes = minutes
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        CompactChoicePill(
                            label = "Custom",
                            selected = isCustomDuration,
                            reducedMotion = reducedMotion,
                            onClick = {
                                isCustomDuration = true
                                customDurationText = durationMinutes.toString()
                            },
                            modifier = Modifier.weight(1.25f)
                        )
                    }

                    AnimatedVisibility(
                        visible = isCustomDuration,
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
                                        val next = (durationMinutes - 5).coerceAtLeast(1)
                                        durationMinutes = next
                                        customDurationText = next.toString()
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
                                            value = customDurationText,
                                            onValueChange = { raw ->
                                                val digits = raw.filter { it.isDigit() }.take(3)
                                                customDurationText = digits
                                                digits.toIntOrNull()?.let { parsed ->
                                                    if (parsed in 1..480) durationMinutes = parsed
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
                                        val next = (durationMinutes + 5).coerceAtMost(480)
                                        durationMinutes = next
                                        customDurationText = next.toString()
                                    }

                                }
                            }
                        }

                    }
                }
            }

            // ENERGY: Animated sliding segmented control
            EditorSection(label = "Energy required") {
                SlidingSegmentedControl(
                    options = FlowEnergy.entries,
                    selectedOption = energy,
                    labelFor = { it.label },
                    reducedMotion = reducedMotion,
                    onSelect = { energy = it }
                )
            }

            // FLEXIBILITY & STATUS: Clean compact rows preserving existing editing features
            EditorSection(label = "Flexibility") {
                SlidingSegmentedControl(
                    options = TaskFlexibility.entries,
                    selectedOption = flexibility,
                    labelFor = { it.label },
                    reducedMotion = reducedMotion,
                    onSelect = { flexibility = it }
                )
            }

            if (isEditing) {
                EditorSection(label = "Status") {
                    SlidingSegmentedControl(
                        options = TaskStatus.entries,
                        selectedOption = status,
                        labelFor = { it.label },
                        reducedMotion = reducedMotion,
                        onSelect = { status = it }
                    )
                }
            }

            // SUBTASKS: Lightweight animated checklist
            EditorSection(
                label = "Subtasks",
                trailingText = if (subtasks.isNotEmpty()) "${subtasks.count { it.isCompleted }}/${subtasks.size} done" else null
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    subtasks.forEach { sub ->
                        androidx.compose.runtime.key(sub.id) {
                            AnimatedVisibility(
                                visible = true,
                                enter = fadeIn(DayloopMotion.fastSpec(reducedMotion)) + expandVertically(DayloopMotion.fastSpec(reducedMotion)),
                                exit = fadeOut(DayloopMotion.fastSpec(reducedMotion)) + shrinkVertically(DayloopMotion.fastSpec(reducedMotion))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceSecondary.copy(alpha = 0.65f))
                                        .clickable {
                                            subtasks = subtasks.map { item ->
                                                if (item.id == sub.id) item.copy(isCompleted = !item.isCompleted) else item
                                            }
                                        }
                                        .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (sub.isCompleted) colors.brandPrimary else Color.Transparent
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (sub.isCompleted) {
                                            Icon(
                                                imageVector = DayloopIcons.Check,
                                                contentDescription = null,
                                                tint = if (colors.isDark) PineGreen else Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.borderSubtle)
                                            )
                                        }
                                    }
                                    Text(
                                        text = sub.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (sub.isCompleted) FontWeight.Normal else FontWeight.Medium
                                        ),
                                        color = if (sub.isCompleted) colors.textSecondary else colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                subtasks = subtasks.filterNot { it.id == sub.id }
                                            }
                                            .semantics { contentDescription = "Remove subtask ${sub.title}" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = DayloopIcons.Close,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Inline add subtask row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceSecondary)
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (newSubtaskTitle.isEmpty()) {
                                Text(
                                    text = "Add a subtask…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary.copy(alpha = 0.7f)
                                )
                            }
                            BasicTextField(
                                value = newSubtaskTitle,
                                onValueChange = { newSubtaskTitle = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = colors.textPrimary
                                ),
                                cursorBrush = SolidColor(colors.brandPrimary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = {
                                    val trimmed = newSubtaskTitle.trim()
                                    if (trimmed.isNotEmpty()) {
                                        subtasks = subtasks + SubtaskItem(title = trimmed)
                                        newSubtaskTitle = ""
                                    }
                                }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (newSubtaskTitle.isNotBlank()) ForestGreen else colors.surfaceTinted
                                )
                                .clickable {
                                    val trimmed = newSubtaskTitle.trim()
                                    if (trimmed.isNotEmpty()) {
                                        subtasks = subtasks + SubtaskItem(title = trimmed)
                                        newSubtaskTitle = ""
                                    }
                                }
                                .semantics { contentDescription = "Add subtask" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = DayloopIcons.Plus,
                                contentDescription = null,
                                tint = when {
                                    newSubtaskTitle.isNotBlank() -> Color.White
                                    else -> colors.brandPrimaryText
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }

        // Sticky Save footer featuring DAYLOOP Forest Green (#27865B)
        HorizontalDivider(color = colors.divider)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfacePrimary)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = saveError != null,
                enter = fadeIn(DayloopMotion.fastSpec(reducedMotion)) +
                    expandVertically(DayloopMotion.fastSpec(reducedMotion)),
                exit = fadeOut(DayloopMotion.fastSpec(reducedMotion)) +
                    shrinkVertically(DayloopMotion.fastSpec(reducedMotion))
            ) {
                saveError?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.priorityUrgentContent
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onCancel,
                    enabled = !isSaving,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = "Cancel",
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                val saveInteraction = remember { MutableInteractionSource() }
                val savePressed by saveInteraction.collectIsPressedAsState()
                val saveScale by animateFloatAsState(
                    targetValue = if (savePressed) 0.97f else 1f,
                    animationSpec = DayloopMotion.fastSpec(reducedMotion),
                    label = "save_task_scale"
                )

                Button(
                    onClick = { submitTask() },
                    enabled = !isSaving && !showExactAlarmDialog,
                    interactionSource = saveInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .graphicsLayer {
                            scaleX = saveScale
                            scaleY = saveScale
                        },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ForestGreen,
                        contentColor = Color.White,
                        disabledContainerColor = ForestGreen,
                        disabledContentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp
                    )
                ) {
                    AnimatedContent(
                        targetState = isSaving,
                        transitionSpec = {
                            fadeIn(DayloopMotion.fastSpec(reducedMotion)) togetherWith
                                fadeOut(DayloopMotion.fastSpec(reducedMotion))
                        },
                        label = "save_button_feedback"
                    ) { saving ->
                        if (saving) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(17.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Saving...",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        } else {
                            Text(
                                text = if (isEditing) "Save changes" else "Save task",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                }
            }
        }
    }

    if (showExactAlarmDialog) {
        AlertDialog(
            onDismissRequest = { showExactAlarmDialog = false },
            title = { Text("Task saved; alerts need access") },
            text = {
                Text(
                    "Your task was saved, but Android couldn't schedule the selected reminder or deadline alert without exact-alarm access. " +
                        "Enable access, return to DAYLOOP, then save again to schedule it."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showExactAlarmDialog = false
                    onOpenExactAlarmSettings()
                }) { Text("Open settings") }
            },
            dismissButton = {
                TextButton(onClick = { showExactAlarmDialog = false }) {
                    Text("Keep editing")
                }
            },
            containerColor = colors.surfacePrimary
        )
    }
}

@Composable
private fun EditorSection(
    label: String,
    trailingText: String? = null,
    content: @Composable () -> Unit
) {
    val colors = DayloopTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = colors.textPrimary
            )
            if (trailingText != null) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.textSecondary
                )
            }
        }
        content()
    }
}

@Composable
private fun PrioritySelectionTile(
    priority: TaskPriority,
    selected: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "priority_tile_scale"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) priority.containerColor() else colors.surfaceSecondary,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "priority_tile_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) priority.dotColor() else Color.Transparent,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "priority_tile_border"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) priority.textColor() else colors.textSecondary,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "priority_tile_fg"
    )

    Surface(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.5.dp else 0.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.RadioButton,
                    onClick = onClick
                )
                .semantics { this.selected = selected },
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(priority.dotColor())
                )
                Text(
                    text = priority.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = fg,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ScheduleDateTile(
    label: String,
    date: LocalDate?,
    placeholder: String,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    isOverdue: Boolean = false
) {
    val colors = DayloopTheme.colors
    val hasDate = date != null
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    when {
                        isOverdue -> colors.priorityUrgent
                        hasDate -> colors.brandPrimary
                        else -> colors.borderSubtle
                    }
                )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1
            )
            Text(
                text = date?.let {
                    formatRelativeDate(
                        it,
                        dateFormat = LocalDayloopUserPreferences.current.dateFormat
                    )
                } ?: placeholder,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (hasDate) FontWeight.Bold else FontWeight.Medium
                ),
                color = when {
                    isOverdue -> colors.priorityUrgentContent
                    hasDate -> colors.brandPrimaryText
                    else -> colors.textSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (hasDate) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClear)
                    .semantics { contentDescription = "Clear $label" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = DayloopIcons.Close,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
        } else {
            Icon(
                imageVector = if (label.contains("Planned", ignoreCase = true)) {
                    DayloopIcons.CalendarSmall
                } else {
                    DayloopIcons.Clock
                },
                contentDescription = null,
                tint = colors.textSecondary.copy(alpha = 0.5f),
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(15.dp)
            )
        }
    }
}

@Composable
private fun ScheduleTimeTile(
    time: LocalTime?,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = DayloopIcons.Clock,
            contentDescription = null,
            tint = if (time == null) colors.textSecondary else colors.brandPrimaryText,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Scheduled time",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
            Text(
                text = time?.let {
                    DayloopDateTimeFormatter.formatTime(
                        it,
                        LocalDayloopUserPreferences.current.timeFormat
                    )
                } ?: "Not set",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (time == null) FontWeight.Medium else FontWeight.Bold
                ),
                color = if (time == null) colors.textSecondary else colors.brandPrimaryText
            )
        }
        if (time != null) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClear)
                    .semantics { contentDescription = "Clear scheduled time" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = DayloopIcons.Close,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun ReminderEditorRow(
    reminder: TaskReminderDraft,
    plannedDate: LocalDate?,
    scheduledTime: LocalTime?,
    onEdit: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = DayloopTheme.colors
    val userPreferences = LocalDayloopUserPreferences.current
    var reminderIsInvalid = false
    val scheduledDescription = try {
        val epochMillis = TaskReminderTime.resolve(
            type = reminder.type,
            plannedDate = plannedDate,
            scheduledTime = scheduledTime,
            customAtEpochMillis = reminder.customAtEpochMillis
        )
        if (epochMillis <= System.currentTimeMillis()) {
            reminderIsInvalid = true
            "Reminder time is in the past. Choose a future date and time."
        } else {
            DayloopDateTimeFormatter.formatDateTime(
                java.time.Instant.ofEpochMilli(epochMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime(),
                userPreferences.dateFormat,
                userPreferences.timeFormat
            )
        }
    } catch (exception: IllegalArgumentException) {
        reminderIsInvalid = true
        when {
            reminder.type == TaskReminderType.CUSTOM -> "Choose a reminder date and time."
            plannedDate == null -> "Choose a planned date first."
            scheduledTime == null -> "Choose a scheduled time first."
            else -> "Choose a future reminder time."
        }
    }
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = colors.surfaceSecondary
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(onClick = onEdit).padding(vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    reminder.type.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Text(
                    scheduledDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (reminderIsInvalid) colors.priorityUrgentContent else colors.textSecondary
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove)
                    .semantics { contentDescription = "Remove ${reminder.type.label} reminder" },
                contentAlignment = Alignment.Center
            ) {
                Icon(DayloopIcons.Close, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun CompactChoicePill(
    label: String,
    selected: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.brandPrimary else colors.surfaceSecondary,
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "duration_pill_bg"
    )
    val fg by animateColorAsState(
        targetValue = when {
            selected && colors.isDark -> PineGreen
            selected -> Color.White
            else -> colors.textPrimary
        },
        animationSpec = DayloopMotion.fastSpec(reducedMotion),
        label = "duration_pill_fg"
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
private fun <T> SlidingSegmentedControl(
    options: List<T>,
    selectedOption: T,
    labelFor: (T) -> String,
    reducedMotion: Boolean,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DayloopTheme.colors
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
    val activeFg = if (colors.isDark) PineGreen else Color.White

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(13.dp),
        color = colors.surfaceSecondary
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp)
                .height(38.dp)
        ) {
            val segmentWidth = maxWidth / options.size
            val offsetX by animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = DayloopMotion.spec(DayloopMotion.MediumDuration, reducedMotion),
                label = "editor_segment_offset"
            )

            Box(
                modifier = Modifier
                    .offset(x = offsetX)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.brandPrimary)
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                options.forEach { option ->
                    val isSelected = option == selectedOption
                    val fg by animateColorAsState(
                        targetValue = if (isSelected) activeFg else colors.textPrimary,
                        animationSpec = DayloopMotion.fastSpec(reducedMotion),
                        label = "editor_segment_fg"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.RadioButton) { onSelect(option) }
                            .semantics { selected = isSelected },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = labelFor(option),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Task Editor (Light)")
@Composable
private fun TaskEditorLightPreview() {
    DAYLOOPTheme(darkTheme = false) {
        Surface(color = DayloopTheme.colors.surfacePrimary) {
            TaskEditorContent(
                existingTask = null,
                isSaving = false,
                onSavingChange = {},
                plannedDate = LocalDate.now(),
                deadline = LocalDate.now().plusDays(2),
                deadlineAlertPreference = DeadlineAlertPreference.ONE_DAY_BEFORE,
                onDeadlineAlertPreferenceChange = {},
                onPickPlannedDate = {},
                onClearPlannedDate = {},
                scheduledTime = LocalTime.of(9, 0),
                reminders = emptyList(),
                notificationsEnabled = true,
                onPickScheduledTime = {},
                onClearScheduledTime = {},
                onPickDeadline = {},
                onClearDeadline = {},
                onAddReminder = {},
                onEditReminder = {},
                onRemoveReminder = {},
                onSave = { _, _ -> TaskReminderSaveResult.Saved },
                onSaveComplete = {},
                onOpenExactAlarmSettings = {},
                onOpenNotificationSettings = {},
                onCancel = {}
            )
        }
    }
}

@Preview(name = "Task Editor (Dark)")
@Composable
private fun TaskEditorDarkPreview() {
    DAYLOOPTheme(darkTheme = true) {
        Surface(color = DayloopTheme.colors.surfacePrimary) {
            TaskEditorContent(
                existingTask = null,
                isSaving = false,
                onSavingChange = {},
                plannedDate = LocalDate.now(),
                deadline = LocalDate.now().plusDays(2),
                deadlineAlertPreference = DeadlineAlertPreference.ONE_DAY_BEFORE,
                onDeadlineAlertPreferenceChange = {},
                onPickPlannedDate = {},
                onClearPlannedDate = {},
                scheduledTime = LocalTime.of(9, 0),
                reminders = emptyList(),
                notificationsEnabled = true,
                onPickScheduledTime = {},
                onClearScheduledTime = {},
                onPickDeadline = {},
                onClearDeadline = {},
                onAddReminder = {},
                onEditReminder = {},
                onRemoveReminder = {},
                onSave = { _, _ -> TaskReminderSaveResult.Saved },
                onSaveComplete = {},
                onOpenExactAlarmSettings = {},
                onOpenNotificationSettings = {},
                onCancel = {}
            )
        }
    }
}
