package ai.reality.agent.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.unit.dp
import ai.reality.agent.data.preferences.LanguagePreference
import ai.reality.agent.data.preferences.SettingsRepository
import ai.reality.agent.data.preferences.ThemePreference
import ai.reality.agent.presentation.shared.BackButton
import ai.reality.agent.presentation.shared.ScreenScaffold
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: SettingsRepository,
    onBack: () -> Unit,
    onClearConversations: suspend () -> Unit,
) {
    val current by settings.settings.collectAsState()
    var showClearDialog by remember { mutableStateOf(false) }
    var clearError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    ScreenScaffold(title = "Settings", navigationIcon = { BackButton(onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemePreference.entries.forEach { theme ->
                    OutlinedButton(onClick = { settings.setTheme(theme) }) {
                        Text(if (current.theme == theme) "✓ ${theme.name.lowercase().replaceFirstChar(Char::uppercase)}" else theme.name.lowercase().replaceFirstChar(Char::uppercase))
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
            Text("Conversation management", style = MaterialTheme.typography.titleMedium)
            Text("Saved messages remain on this device until you clear them.")
            Button(onClick = { showClearDialog = true }) { Text("Delete all conversations") }
            clearError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Text("About", style = MaterialTheme.typography.titleMedium)
            Text("REALITY AI AGENT · Version 1.0.0")
            Text("AI provider: local development only. No remote model is configured.")
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Delete all saved messages?") },
            text = { Text("This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            onClearConversations()
                            clearError = null
                        } catch (_: Exception) {
                            clearError = "Could not delete saved messages."
                        }
                    }
                    showClearDialog = false
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            },
        )
    }
}
