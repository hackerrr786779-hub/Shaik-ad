package ai.reality.agent.presentation.chat

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import ai.reality.agent.data.preferences.ProviderPreference
import ai.reality.agent.data.preferences.SettingsRepository
import ai.reality.agent.domain.chat.ChatInput
import ai.reality.agent.domain.model.ChatMessage
import ai.reality.agent.domain.model.Conversation
import ai.reality.agent.domain.model.MessageRole
import ai.reality.agent.presentation.shared.BackButton
import ai.reality.agent.presentation.shared.ScreenScaffold
import ai.reality.agent.voice.VoiceAssistant
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    settings: SettingsRepository,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val appSettings by settings.settings.collectAsState()
    var draft by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    var showConversationPicker by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf("Voice ready") }
    var speechInitialized by remember { mutableStateOf(false) }
    var lastSpokenMessageId by remember { mutableStateOf<Long?>(null) }
    var wasVoiceOutputEnabled by remember { mutableStateOf(appSettings.voiceOutputEnabled) }
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val latestTranscriptHandler by rememberUpdatedState<(String) -> Unit>({ draft = it })
    val latestVoiceStatusHandler by rememberUpdatedState<(String) -> Unit>({ voiceStatus = it })
    val voiceAssistant = remember(context) {
        VoiceAssistant(
            context = context,
            onTranscript = { latestTranscriptHandler(it) },
            onStatus = { latestVoiceStatusHandler(it) },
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
    LaunchedEffect(state.messages.size, state.isSending) {
        val lastItem = state.messages.size + if (state.isSending) 1 else 0
        if (lastItem > 0) listState.animateScrollToItem(lastItem - 1)
    }
    LaunchedEffect(state.messages.lastOrNull()?.id, state.isLoading, appSettings.voiceOutputEnabled) {
        if (state.isLoading) return@LaunchedEffect
        val latest = state.messages.lastOrNull()
        if (!speechInitialized) {
            speechInitialized = true
            lastSpokenMessageId = latest?.id
            return@LaunchedEffect
        }
        if (appSettings.voiceOutputEnabled &&
            latest?.role == MessageRole.ASSISTANT &&
            latest.id != lastSpokenMessageId
        ) {
            lastSpokenMessageId = latest.id
            voiceAssistant.speak(latest.content, appSettings.voiceLanguageTag)
        }
    }
    LaunchedEffect(appSettings.voiceOutputEnabled) {
        if (wasVoiceOutputEnabled && !appSettings.voiceOutputEnabled) voiceAssistant.stopSpeaking()
        wasVoiceOutputEnabled = appSettings.voiceOutputEnabled
    }

    ScreenScaffold(
        title = "AI Chat",
        navigationIcon = { BackButton(onBack) },
        actions = {
            TextButton(onClick = { showConversationPicker = true }, enabled = !state.isSending) {
                Text("History")
            }
            TextButton(onClick = viewModel::createConversation, enabled = !state.isSending) { Text("New") }
            TextButton(
                onClick = { showClearDialog = true },
                enabled = state.messages.isNotEmpty() && !state.isSending,
            ) {
                Text("Clear")
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        ) {
            Text(
                if (appSettings.provider == ProviderPreference.LOCAL) {
                    "Local development provider · no AI model connected"
                } else {
                    "OpenAI-compatible provider · requests are sent to your configured endpoint"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(vertical = 6.dp),
            )
            Text(
                state.conversations.firstOrNull { it.id == state.conversationId }?.title ?: "Conversation",
                style = MaterialTheme.typography.titleSmall,
            )
            state.error?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                if (state.canRetry) {
                    TextButton(onClick = viewModel::retry, enabled = !state.isSending) { Text("Retry response") }
                }
            }
            if (state.isLoading) {
                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Text("Loading saved conversation…", modifier = Modifier.padding(top = 12.dp))
                }
            } else if (state.messages.isEmpty()) {
                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("A clear start.", style = MaterialTheme.typography.headlineSmall)
                    Text("Your messages are stored on this device.", modifier = Modifier.padding(top = 8.dp))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp),
                ) {
                    items(state.messages, key = ChatMessage::id) { message -> MessageBubble(message) }
                    if (state.isSending) item { Text("Waiting for response…", color = MaterialTheme.colorScheme.secondary) }
                }
            }
            if (appSettings.voiceInputEnabled) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(voiceStatus, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = {
                            if (voiceAssistant.isListening) voiceAssistant.stopListening()
                            else if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                                android.content.pm.PackageManager.PERMISSION_GRANTED
                            ) voiceAssistant.startListening(appSettings.voiceLanguageTag)
                            else microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        enabled = !state.isSending,
                    ) { Text(if (voiceAssistant.isListening) "Cancel voice" else "Speak") }
                }
            }
            if (draft.length > ChatInput.MAX_MESSAGE_LENGTH) {
                Text(
                    "Messages are limited to ${ChatInput.MAX_MESSAGE_LENGTH} characters.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Message…") },
                    maxLines = 5,
                    enabled = !state.isLoading && !state.isSending && state.conversationId != null,
                )
                Button(
                    onClick = {
                        viewModel.send(draft)
                        draft = ""
                    },
                    enabled = draft.isNotBlank() &&
                        draft.length <= ChatInput.MAX_MESSAGE_LENGTH &&
                        !state.isLoading &&
                        !state.isSending &&
                        state.conversationId != null,
                ) { Text("Send") }
            }
            if (appSettings.voiceOutputEnabled &&
                (voiceStatus.startsWith("Speaking") || voiceStatus.startsWith("Preparing speech"))
            ) {
                TextButton(onClick = voiceAssistant::stopSpeaking) { Text("Stop speech") }
            }
        }
    }

    if (showConversationPicker) {
        AlertDialog(
            onDismissRequest = { showConversationPicker = false },
            title = { Text("Conversation history") },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp)) {
                    items(state.conversations, key = Conversation::id) { conversation ->
                        TextButton(
                            onClick = {
                                viewModel.selectConversation(conversation.id)
                                showConversationPicker = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(conversation.title, maxLines = 2) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showConversationPicker = false }) { Text("Done") } },
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear conversation?") },
            text = { Text("This permanently removes the messages saved for this conversation.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearConversation()
                    showClearDialog = false
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val isUser = message.role == MessageRole.USER
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier.fillMaxWidth(0.9f)
                .background(
                    color = if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                    else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                )
                .padding(14.dp),
        ) {
            Text(
                if (isUser) "YOU" else "REALITY · ASSISTANT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            Text(message.content, modifier = Modifier.padding(top = 4.dp))
            Text(
                SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(message.createdAt)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                modifier = Modifier.align(Alignment.End).padding(top = 5.dp),
            )
        }
    }
}
