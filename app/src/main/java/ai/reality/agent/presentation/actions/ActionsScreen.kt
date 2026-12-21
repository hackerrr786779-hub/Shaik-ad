package ai.reality.agent.presentation.actions

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ai.reality.agent.domain.model.ActionKind
import ai.reality.agent.domain.model.TaskRequest
import ai.reality.agent.presentation.shared.BackButton
import ai.reality.agent.presentation.shared.ScreenScaffold
import java.util.UUID

@Composable
fun ActionsScreen(viewModel: ActionsViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var selected by remember { mutableStateOf(ActionKind.OPEN_WEBSITE) }
    var packageName by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var reminderTitle by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("10") }
    var formError by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<TaskRequest?>(null) }
    var showConfirm by remember { mutableStateOf(false) }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val request = pending
        if (granted && request != null) viewModel.run(request, confirmed = true)
        else if (!granted) viewModel.reportError("Notification permission was denied. The reminder was not scheduled.")
        pending = null
    }

    val requestOrNull = {
        runCatching {
            val parameters = when (selected) {
                ActionKind.OPEN_APP -> mapOf("packageName" to packageName)
                ActionKind.OPEN_WEBSITE -> mapOf("url" to url)
                ActionKind.CREATE_REMINDER -> {
                    val delay = minutes.toLongOrNull() ?: error("Enter reminder delay in minutes.")
                    require(delay in 1..525_600) { "Reminder delay must be from 1 minute to 1 year." }
                    mapOf(
                        "title" to reminderTitle,
                        "atEpochMillis" to (System.currentTimeMillis() + delay * 60_000).toString(),
                    )
                }
            }
            TaskRequest(UUID.randomUUID().toString(), selected, parameters)
        }.onFailure { formError = it.message ?: "Check the action details." }
            .getOrNull()
    }

    ScreenScaffold(title = "Assistant Actions", navigationIcon = { BackButton(onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Actions are explicitly initiated here. AI text is never executed as a command.")
            ActionKind.entries.forEach { kind ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = selected == kind, onClick = { selected = kind })
                    Text(
                        when (kind) {
                            ActionKind.OPEN_APP -> "Open installed app"
                            ActionKind.OPEN_WEBSITE -> "Open website"
                            ActionKind.CREATE_REMINDER -> "Create reminder"
                        },
                    )
                }
            }
            when (selected) {
                ActionKind.OPEN_APP -> OutlinedTextField(
                    value = packageName,
                    onValueChange = { packageName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Installed app package name") },
                    placeholder = { Text("com.example.app") },
                    singleLine = true,
                )
                ActionKind.OPEN_WEBSITE -> OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Website URL") },
                    placeholder = { Text("https://example.com") },
                    singleLine = true,
                )
                ActionKind.CREATE_REMINDER -> {
                    OutlinedTextField(
                        value = reminderTitle,
                        onValueChange = { reminderTitle = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Reminder text") },
                    )
                    OutlinedTextField(
                        value = minutes,
                        onValueChange = { minutes = it.filter(Char::isDigit).take(6) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Remind me in minutes") },
                        singleLine = true,
                    )
                    Text("Android may delay reminders to save battery. Notification permission is needed on Android 13 and newer.")
                }
            }
            Button(
                onClick = {
                    formError = null
                    val request = requestOrNull()
                    if (request == null) return@Button
                    val requiresConfirmation = viewModel.requiresConfirmation(request)
                    if (requiresConfirmation == true) {
                        pending = request
                        showConfirm = true
                    } else if (requiresConfirmation == false) {
                        viewModel.run(request, confirmed = false)
                    }
                },
                enabled = !state.isRunning,
            ) {
                Text(if (state.isRunning) "Working…" else "Run action")
            }
            formError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.result?.let { result ->
                Text(
                    result.result ?: "Task state: ${result.state.name.lowercase()}",
                    color = if (result.state.name == "FAILED") MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.secondary,
                )
            }
            OutlinedButton(onClick = onBack) { Text("Back to dashboard") }
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = {
                showConfirm = false
                pending = null
            },
            title = { Text("Schedule this reminder?") },
            text = { Text("A notification will be scheduled. This cannot be undone from this screen.") },
            confirmButton = {
                TextButton(onClick = {
                    val request = pending
                    showConfirm = false
                    if (request != null) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.run(request, confirmed = true)
                            pending = null
                        }
                    }
                }) { Text("Confirm schedule") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showConfirm = false
                    pending = null
                }) { Text("Cancel") }
            },
        )
    }
}
