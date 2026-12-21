package ai.reality.agent.presentation.coding

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import ai.reality.agent.domain.model.CodingTask
import ai.reality.agent.domain.model.CodingTaskStatus
import ai.reality.agent.domain.model.ProjectFileInfo
import ai.reality.agent.domain.model.ProjectType
import ai.reality.agent.data.preferences.SettingsRepository
import ai.reality.agent.data.preferences.ProviderPreference
import ai.reality.agent.presentation.shared.BackButton
import ai.reality.agent.presentation.shared.ScreenScaffold
import ai.reality.agent.voice.VoiceAssistant

@Composable
fun CodingAgentScreen(
    viewModel: CodingAgentViewModel,
    settings: SettingsRepository,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val appSettings by settings.settings.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var showDeleteProjectDialog by remember { mutableStateOf(false) }
    var showDeleteFileDialog by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf("Voice task input") }
    val context = LocalContext.current
    var taskDraft by remember(state.selectedProject?.id) { mutableStateOf("") }
    var projectName by remember { mutableStateOf("") }
    var projectDescription by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(ProjectType.WEB_APP) }
    var typeMenuExpanded by remember { mutableStateOf(false) }
    val transcriptHandler by rememberUpdatedState<(String) -> Unit>({ taskDraft = it })
    val statusHandler by rememberUpdatedState<(String) -> Unit>({ voiceStatus = it })
    val voiceAssistant = remember(context) {
        VoiceAssistant(
            context,
            onTranscript = { transcriptHandler(it) },
            onStatus = { statusHandler(it) },
        )
    }
    DisposableEffect(voiceAssistant) {
        onDispose { voiceAssistant.release() }
    }
    val microphonePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) voiceAssistant.startListening(appSettings.voiceLanguageTag)
        else voiceStatus = "Microphone permission was denied."
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri: Uri? -> uri?.let(viewModel::exportProject) }

    ScreenScaffold(
        title = "Coding Agent",
        navigationIcon = { BackButton(onBack) },
        actions = {
            if (state.selectedProject != null) {
                TextButton(onClick = viewModel::showProjects, enabled = !state.isWorking) { Text("Projects") }
            }
            TextButton(onClick = onOpenSettings) { Text("Settings") }
        },
    ) { padding ->
        if (state.selectedProject == null) {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(
                        if (appSettings.provider == ProviderPreference.LOCAL) {
                            "Create and edit real starter files on this device. Custom AI planning/code generation requires an OpenAI-compatible provider configured in Settings."
                        } else {
                            "Create and edit real project files. AI planning/code generation uses the provider endpoint configured in Settings."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    Button(onClick = { showCreateDialog = true }) { Text("New project") }
                    Text("YOUR PROJECTS", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 18.dp))
                }
                if (state.projects.isEmpty()) {
                    item { Text("No projects yet. Create one to start with a real starter project.") }
                }
                items(state.projects, key = { it.id }) { project ->
                    Card(
                        onClick = { viewModel.selectProject(project.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(project.name, style = MaterialTheme.typography.titleMedium)
                            Text("${project.type.label} · ${project.type.stack}", style = MaterialTheme.typography.bodySmall)
                            if (project.description.isNotBlank()) Text(project.description, maxLines = 2)
                        }
                    }
                }
                state.error?.let { error -> item { ErrorText(error) } }
            }
        } else {
            ProjectWorkspaceContent(
                viewModel = viewModel,
                state = state,
                contentPadding = padding,
                taskDraft = taskDraft,
                onTaskDraftChange = { taskDraft = it },
                voiceStatus = voiceStatus,
                onSpeak = {
                    if (voiceAssistant.isListening) voiceAssistant.stopListening()
                    else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    ) voiceAssistant.startListening(appSettings.voiceLanguageTag)
                    else microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
                },
                onExport = {
                    val name = state.selectedProject?.name.orEmpty()
                        .replace(Regex("[^A-Za-z0-9._-]"), "_")
                        .take(50)
                    exportLauncher.launch("${name.ifBlank { "reality-project" }}.zip")
                },
                onDeleteProject = { showDeleteProjectDialog = true },
            )
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create project") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = projectName,
                        onValueChange = { projectName = it.take(80) },
                        label = { Text("Project name") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = projectDescription,
                        onValueChange = { projectDescription = it.take(2_000) },
                        label = { Text("Description (optional)") },
                        maxLines = 3,
                    )
                    TextButton(onClick = { typeMenuExpanded = true }) {
                        Text("Type: ${selectedType.label} ▾")
                    }
                    DropdownMenu(expanded = typeMenuExpanded, onDismissRequest = { typeMenuExpanded = false }) {
                        ProjectType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.label) },
                                onClick = {
                                    selectedType = type
                                    typeMenuExpanded = false
                                },
                            )
                        }
                    }
                    Text("Stack: ${selectedType.stack}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.createProject(projectName, projectDescription, selectedType)
                    showCreateDialog = false
                    projectName = ""
                    projectDescription = ""
                }) { Text("Create starter") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } },
        )
    }

    if (showDeleteProjectDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteProjectDialog = false },
            title = { Text("Delete project and files?") },
            text = { Text("This permanently removes the local workspace and its task history.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteProject()
                    showDeleteProjectDialog = false
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteProjectDialog = false }) { Text("Cancel") } },
        )
    }

    if (showDeleteFileDialog) {
        val selected = state.selectedFile
        AlertDialog(
            onDismissRequest = { showDeleteFileDialog = false },
            title = { Text("Delete project file?") },
            text = { Text(selected?.path.orEmpty()) },
            confirmButton = {
                TextButton(onClick = {
                    selected?.let(viewModel::deleteFile)
                    showDeleteFileDialog = false
                }) { Text("Delete file") }
            },
            dismissButton = { TextButton(onClick = { showDeleteFileDialog = false }) { Text("Cancel") } },
        )
    }

    state.selectedFile?.let { selected ->
        ProjectFileDialog(
            file = selected,
            content = state.fileContent,
            editing = state.isEditingFile,
            onContentChanged = viewModel::editFileContent,
            onEdit = { viewModel.setEditingFile(true) },
            onSave = viewModel::saveFile,
            onDelete = { showDeleteFileDialog = true },
            onDismiss = viewModel::dismissFile,
        )
    }
}

@Composable
private fun ProjectWorkspaceContent(
    viewModel: CodingAgentViewModel,
    state: CodingAgentUiState,
    contentPadding: androidx.compose.foundation.layout.PaddingValues,
    taskDraft: String,
    onTaskDraftChange: (String) -> Unit,
    voiceStatus: String,
    onSpeak: () -> Unit,
    onExport: () -> Unit,
    onDeleteProject: () -> Unit,
) {
    val project = state.selectedProject ?: return
    LazyColumn(
        Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(project.name, style = MaterialTheme.typography.headlineSmall)
            Text("${project.type.label} · ${project.type.stack}", style = MaterialTheme.typography.bodySmall)
            if (project.description.isNotBlank()) Text(project.description)
            OutlinedTextField(
                value = taskDraft,
                onValueChange = { onTaskDraftChange(it.take(4_000)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Describe a coding task in Hindi, English, or Hinglish") },
                placeholder = { Text("Add login, leaderboard, and a simple multiplayer lobby…") },
                maxLines = 5,
                enabled = !state.isWorking,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        viewModel.runTask(taskDraft)
                        onTaskDraftChange("")
                    },
                    enabled = !state.isWorking && taskDraft.isNotBlank(),
                ) { Text("Plan and generate") }
                OutlinedButton(onClick = onSpeak, enabled = !state.isWorking) {
                    Text(if (voiceStatus.startsWith("Listening")) "Cancel voice" else "Speak")
                }
            }
            Text(voiceStatus, style = MaterialTheme.typography.bodySmall)
            if (state.isWorking) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator()
                    Text("Planning, validating tool calls, writing files, and reviewing source…")
                    TextButton(onClick = viewModel::cancelTask) { Text("Cancel") }
                }
            }
            state.error?.let { ErrorText(it) }
            state.message?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.secondary)
                TextButton(onClick = viewModel::clearMessage) { Text("Dismiss") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExport) { Text("Export ZIP") }
                OutlinedButton(onClick = viewModel::runBuildAndTests) { Text("Build / test") }
                TextButton(onClick = onDeleteProject) { Text("Delete project") }
            }
            state.buildReport?.let { report ->
                Text(
                    "${report.status.name}: ${report.message}",
                    color = if (report.status == ai.reality.agent.domain.model.BuildStatus.FAILED) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                )
            }
            Text("PROJECT FILES (${state.files.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (state.files.isEmpty()) {
            item { Text("This workspace has no files yet.") }
        }
        items(state.files, key = { it.path }) { file -> ProjectFileRow(file) { viewModel.openFile(file) } }
        item {
            Text("TASK HISTORY", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
        }
        if (state.tasks.isEmpty()) {
            item { Text("Coding tasks and progress will appear here.") }
        }
        items(state.tasks, key = { it.id }) { task -> CodingTaskCard(task, taskDraft, onTaskDraftChange, viewModel) }
    }
}

@Composable
private fun ProjectFileRow(file: ProjectFileInfo, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(file.path, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text("${file.sizeBytes} B", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun CodingTaskCard(
    task: CodingTask,
    taskDraft: String,
    onTaskDraftChange: (String) -> Unit,
    viewModel: CodingAgentViewModel,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${task.status.name.replace('_', ' ')} · ${task.filesWritten} files", style = MaterialTheme.typography.labelLarge)
            Text(task.request, maxLines = 3)
            if (task.plan.isNotBlank()) Text(task.plan, style = MaterialTheme.typography.bodySmall)
            task.error?.let { ErrorText(it) }
            if (task.status == CodingTaskStatus.WAITING_FOR_INPUT) {
                Text("Clarification needed: ${task.result.orEmpty()}")
                OutlinedButton(
                    onClick = { viewModel.runTask(taskDraft, task.id); onTaskDraftChange("") },
                    enabled = taskDraft.isNotBlank() && !viewModel.state.value.isWorking,
                ) { Text("Answer and continue") }
            } else if (task.status in setOf(
                    CodingTaskStatus.INTERRUPTED,
                    CodingTaskStatus.CANCELLED,
                    CodingTaskStatus.FAILED,
                )
            ) {
                OutlinedButton(
                    onClick = {
                        viewModel.runTask(taskDraft.ifBlank { "Continue with the original request." }, task.id)
                        onTaskDraftChange("")
                    },
                    enabled = !viewModel.state.value.isWorking,
                ) { Text("Resume task") }
            }
        }
    }
}

@Composable
private fun ProjectFileDialog(
    file: ProjectFileInfo,
    content: String,
    editing: Boolean,
    onContentChanged: (String) -> Unit,
    onEdit: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(file.path, maxLines = 2) },
        text = {
            if (editing) {
                OutlinedTextField(
                    value = content,
                    onValueChange = onContentChanged,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    maxLines = 18,
                )
            } else {
                val scroll = rememberScrollState()
                Text(
                    content,
                    modifier = Modifier.heightIn(max = 440.dp).verticalScroll(scroll),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            if (editing) TextButton(onClick = onSave) { Text("Save") }
            else TextButton(onClick = onEdit) { Text("Edit") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Text("Delete") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
    )
}

@Composable
private fun ErrorText(message: String) {
    Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
}
