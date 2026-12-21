package ai.reality.agent.presentation.memory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ai.reality.agent.domain.model.ChatMessage
import ai.reality.agent.domain.model.MessageRole
import ai.reality.agent.presentation.shared.BackButton
import ai.reality.agent.presentation.shared.ScreenScaffold

@Composable
fun MemoryScreen(viewModel: MemoryViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    ScreenScaffold(title = "Memory", navigationIcon = { BackButton(onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Text("Search messages saved on this device.", style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::search,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                placeholder = { Text("Search conversation history") },
                singleLine = true,
            )
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (state.messages.isEmpty() && state.error == null) {
                Text(
                    if (state.query.isBlank()) "No saved messages yet." else "No matching messages.",
                    modifier = Modifier.padding(top = 20.dp),
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.messages, key = ChatMessage::id) { message ->
                        Column(
                            Modifier.fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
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
        }
    }
}
