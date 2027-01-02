package com.nash.dayloop.debug

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nash.dayloop.data.DemoDataClearResult
import com.nash.dayloop.data.DemoDataGenerator
import com.nash.dayloop.data.DemoDataResult
import com.nash.dayloop.ui.components.DayloopHeroHeader
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.theme.DAYLOOPTheme
import com.nash.dayloop.ui.theme.DayloopTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class DemoDataActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DAYLOOPTheme {
                DemoDataScreen(onBack = ::finish)
            }
        }
    }
}

@Composable
private fun DemoDataScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val generator = remember(context) { DemoDataGenerator(context.applicationContext) }
    val colors = DayloopTheme.colors
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var showClearConfirmation by remember { mutableStateOf(false) }
    var resultMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun runOperation(operation: suspend () -> String) {
        if (busy) return
        busy = true
        errorMessage = null
        scope.launch {
            try {
                resultMessage = operation()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e(TAG, "Unable to update DAYLOOP demo data.", exception)
                errorMessage = exception.localizedMessage
                    ?: "The demo data could not be updated. Please try again."
            } finally {
                busy = false
            }
        }
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("Clear demo data?") },
            text = {
                Text("Only DAYLOOP demo tasks, activity, and reminders will be removed. Your personal tasks will stay.")
            },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        showClearConfirmation = false
                        runOperation {
                            generator.clear().toMessage()
                        }
                    }
                ) {
                    Text("Clear demo data")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            TextButton(onClick = onBack) {
                Text("Back to Settings")
            }
            DayloopHeroHeader(
                title = "A month of DAYLOOP",
                subtitle = "Preview realistic tasks, reminders, and recorded progress.",
                icon = DayloopIcons.Sparkle
            )
            Text(
                text = "Demo records use a dedicated ID range. Generate again to refresh them; personal tasks and preferences are left alone.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )

            Button(
                onClick = {
                    runOperation {
                        generator.generate().toMessage()
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Generate or refresh demo data")
            }
            OutlinedButton(
                onClick = { showClearConfirmation = true },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Clear demo data")
            }

            if (busy) {
                CircularProgressIndicator()
            }
            errorMessage?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.priorityUrgentContent
                )
            }
            resultMessage?.let {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = colors.surfacePrimary
                ) {
                    Text(
                        text = it,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private fun DemoDataResult.toMessage(): String =
    "Created $taskCount tasks, including $completedCount completed and $overdueCount overdue. " +
        "$postponedCount postponements and $activityCount activity records provide history for Reflection. " +
        "Recorded focus time: ${focusMinutes / 60}h ${focusMinutes % 60}m. " +
        "$scheduledReminderCount of $reminderCount future reminders are scheduled on this device."

private fun DemoDataClearResult.toMessage(): String =
    "Removed $taskCount demo tasks, $activityCount activity records, and $reminderCount demo reminders. " +
        "Personal tasks were not changed."

private const val TAG = "DayloopDemoData"
