package ai.reality.agent.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private data class DashboardItem(val title: String, val subtitle: String, val symbol: String, val route: String)

@Composable
fun DashboardScreen(
    onOpenChat: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenActions: () -> Unit,
    onOpenCodingAgent: () -> Unit,
    onOpenVideoEditor: () -> Unit,
    onOpenPlannedFeature: (String) -> Unit,
) {
    val items = listOf(
        DashboardItem("AI Chat", "Talk with your assistant", "✦", "chat"),
        DashboardItem("Coding Agent", "Create real project files", "{ }", "coding"),
        DashboardItem("Memory", "Manage memories and history", "⌕", "memory"),
        DashboardItem("Assistant Actions", "Apps, websites, reminders", "↗", "actions"),
        DashboardItem("Voice Assistant", "Speak with the chat assistant", "♫", "chat"),
        DashboardItem("Image Studio", "Image tools · planned", "▧", "planned"),
        DashboardItem("Video Editor", "Pick and preview a video", "▶", "video-editor"),
        DashboardItem("Audio Studio", "Audio tools · planned", "◖", "planned"),
        DashboardItem("YouTube Creator", "Creator tools · planned", "▷", "planned"),
        DashboardItem("Settings", "Theme, language and data", "⚙", "settings"),
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("REALITY", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Text("AI AGENT", style = MaterialTheme.typography.headlineLarge)
            }
            Text(
                "R",
                modifier = Modifier
                    .size(54.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
                    .padding(10.dp),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.headlineMedium,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text("A personal assistant workspace.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.68f))
        Spacer(Modifier.height(20.dp))
        Card(
            onClick = onOpenChat,
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
            shape = RoundedCornerShape(22.dp),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("Start a conversation", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text("Local development provider · no model connected", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("YOUR TOOLS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(8.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items) { item ->
                val enabled = item.route != "planned"
                Card(
                    onClick = {
                        when (item.route) {
                            "chat" -> onOpenChat()
                            "memory" -> onOpenMemory()
                            "settings" -> onOpenSettings()
                            "actions" -> onOpenActions()
                            "coding" -> onOpenCodingAgent()
                            "video-editor" -> onOpenVideoEditor()
                            else -> onOpenPlannedFeature(item.title)
                        }
                    },
                    modifier = Modifier.height(116.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(item.symbol, color = if (enabled) MaterialTheme.colorScheme.primary else Color.Gray)
                        Column {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
