package ai.reality.agent.presentation.memory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ai.reality.agent.domain.memory.MemoryInput
import ai.reality.agent.domain.model.ChatMessage
import ai.reality.agent.domain.model.MemoryEntry
import ai.reality.agent.domain.model.MessageRole
import ai.reality.agent.presentation.shared.BackButton
import ai.reality.agent.presentation.shared.ScreenScaffold

@Composable
fun MemoryScreen(viewModel: MemoryViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    var showHistory by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MemoryEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<MemoryEntry?>(null) }
    var draft by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    ScreenScaffold(
        title = "Memory",
        navigationIcon = { BackButton(onBack) },
        actions = {
            if (!showHistory && state.memories.isNotEmpty()) {
                TextButton(onClick = { showClearDialog = true }) { Text("Clear all") }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showHistory) {
                    OutlinedButton(onClick = { showHistory = false }) { Text("User-approved memories") }
                    Button(onClick = { showHistory = true }) { Text("Chat history") }
                } else {
                    Button(onClick = { showHistory = false }) { Text("User-approved memories") }
                    OutlinedButton(onClick = { showHistory = true }) { Text("Chat history") }
                }
            }
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp))
            }
            if (showHistory) {
                Text("Conversation history is separate from long-term memory.", modifier = Modifier.padding(top = 8.dp))
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::search,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
                    placeholder = { Text("Search saved conversation messages") },
                    singleLine = true,
                )
                if (state.messages.isEmpty()) {
                    Text(
                        if (state.query.isBlank()) "No saved messages yet." else "No matching messages.",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 12.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.messages, key = ChatMessage::id) { message ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(
                                    if (message.role == MessageRole.USER) "YOU" else "REALITY · LOCAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                Text(message.content, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Only entries you explicitly save are used as chat context.")
                    TextButton(onClick = {
                        editing = null
                        draft = ""
                        inputError = null
                        showEditor = true
                    }) { Text("Add") }
                }
                if (state.memories.isEmpty()) {
                    Text("No long-term memories saved.", modifier = Modifier.padding(top = 16.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.memories, key = MemoryEntry::id) { memory ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                Text(memory.content)
                                Row {
                                    TextButton(onClick = {
                                        editing = memory
                                        draft = memory.content
                                        inputError = null
                                        showEditor = true
                                    }) { Text("Edit") }
                                    TextButton(onClick = { deleteCandidate = memory }) { Text("Delete") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editing == null) "Save a memory" else "Edit memory") },
            text = {
                Column {
                    Text("Saved in this app and may be included in relevant AI requests or Android device backups. Never save passwords or API keys.")
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        label = { Text("Memory") },
                        maxLines = 5,
                    )
                    inputError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    try {
                        val safeText = MemoryInput.validate(draft)
                        viewModel.saveMemory(editing?.id, safeText)
                        showEditor = false
                    } catch (exception: IllegalArgumentException) {
                        inputError = exception.message
                    }
                }) { Text("Save on this device") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("Cancel") } },
        )
    }

    deleteCandidate?.let { memory ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete this memory?") },
            text = { Text("This entry will no longer be used as chat context.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteMemory(memory.id)
                    deleteCandidate = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } },
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear all memories?") },
            text = { Text("This does not delete conversation history.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearMemories()
                    showClearDialog = false
                }) { Text("Clear all") }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("Cancel") } },
        )
    }
}
