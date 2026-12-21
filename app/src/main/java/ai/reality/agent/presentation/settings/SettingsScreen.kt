package ai.reality.agent.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import ai.reality.agent.data.preferences.LanguagePreference
import ai.reality.agent.data.preferences.ProviderPreference
import ai.reality.agent.data.preferences.SecureApiKeyStore
import ai.reality.agent.data.preferences.SettingsRepository
import ai.reality.agent.data.preferences.ThemePreference
import ai.reality.agent.presentation.shared.BackButton
import ai.reality.agent.presentation.shared.ScreenScaffold
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: SettingsRepository,
    apiKeyStore: SecureApiKeyStore,
    onBack: () -> Unit,
    onOpenMemory: () -> Unit,
    onClearConversations: suspend () -> Unit,
) {
    val current by settings.settings.collectAsState()
    var endpoint by remember(current.endpoint) { mutableStateOf(current.endpoint) }
    var model by remember(current.model) { mutableStateOf(current.model) }
    var apiKeyDraft by remember { mutableStateOf("") }
    var keySaved by remember { mutableStateOf(apiKeyStore.hasKey()) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }
    var clearError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    ScreenScaffold(title = "Settings", navigationIcon = { BackButton(onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemePreference.entries.forEach { theme ->
                    OutlinedButton(onClick = { settings.setTheme(theme) }) {
                        val label = theme.name.lowercase().replaceFirstChar(Char::uppercase)
                        Text(if (current.theme == theme) "✓ $label" else label)
                    }
                }
            }

            Text("Language preference", style = MaterialTheme.typography.titleMedium)
            LanguagePreference.entries.forEach { language ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = current.language == language,
                        onClick = { settings.setLanguage(language) },
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(language.label)
                }
            }
            Text("The selected language guides the configured AI provider. Speech services have their own language availability.")

            Text("AI provider", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProviderPreference.entries.forEach { provider ->
                    OutlinedButton(onClick = { settings.setProvider(provider) }) {
                        Text(
                            if (current.provider == provider) "✓ ${provider.shortName()}"
                            else provider.shortName(),
                        )
                    }
                }
            }
            Text("Local development replies are not a real AI model and work without internet.")
            if (current.provider == ProviderPreference.OPENAI_COMPATIBLE) {
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("HTTPS chat completions endpoint") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Model name") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = apiKeyDraft,
                    onValueChange = { apiKeyDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("API key (optional for local-compatible endpoints)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
                Text(if (keySaved) "An API key is stored encrypted with Android Keystore." else "No API key stored.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        try {
                            settings.setEndpoint(endpoint)
                            settings.setModel(model)
                            if (apiKeyDraft.isNotBlank()) {
                                apiKeyStore.save(apiKeyDraft)
                                apiKeyDraft = ""
                            }
                            keySaved = apiKeyStore.hasKey()
                            saveError = null
                        } catch (_: Exception) {
                            saveError = "Could not securely save provider settings. Check device secure storage."
                        }
                    }) { Text("Save provider settings") }
                    if (keySaved) {
                        TextButton(onClick = {
                            apiKeyStore.clear()
                            keySaved = false
                            apiKeyDraft = ""
                        }) { Text("Remove key") }
                    }
                }
                Text("API keys are sent only to the endpoint above. Use HTTPS; do not enter a key for an untrusted endpoint.")
            }
            saveError?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Text("Voice", style = MaterialTheme.typography.titleMedium)
            PreferenceSwitch(
                title = "Enable speech input",
                checked = current.voiceInputEnabled,
                onCheckedChange = settings::setVoiceInputEnabled,
            )
            PreferenceSwitch(
                title = "Speak assistant responses",
                checked = current.voiceOutputEnabled,
                onCheckedChange = settings::setVoiceOutputEnabled,
            )
            OutlinedTextField(
                value = current.voiceLanguageTag,
                onValueChange = settings::setVoiceLanguageTag,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Speech language tag (for example en-IN or hi-IN)") },
                singleLine = true,
            )
            Text("Speech recognition and voices are provided by Android services; availability and offline support depend on the device.")

            Text("Memory and conversations", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = onOpenMemory) { Text("Manage memories and search history") }
            Text("Saved memory is separate from chat history and is only added with your approval.")
            Button(onClick = { showClearDialog = true }) { Text("Delete all conversations") }
            clearError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Text("About", style = MaterialTheme.typography.titleMedium)
            Text("REALITY AI AGENT · Version 2.0.0")
            Text("No model, paid API, or API key is required for local development mode.")
            Spacer(Modifier.padding(bottom = 16.dp))
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Delete all saved conversations?") },
            text = { Text("This removes all conversation messages and non-default conversations. Long-term memories are kept.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            onClearConversations()
                            clearError = null
                        } catch (_: Exception) {
                            clearError = "Could not delete saved conversations."
                        }
                    }
                    showClearDialog = false
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PreferenceSwitch(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun ProviderPreference.shortName(): String = when (this) {
    ProviderPreference.LOCAL -> "Local"
    ProviderPreference.OPENAI_COMPATIBLE -> "OpenAI-compatible"
}
