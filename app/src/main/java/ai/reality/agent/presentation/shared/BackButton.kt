package ai.reality.agent.presentation.shared

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun BackButton(onBack: () -> Unit) {
    TextButton(onClick = onBack) { Text("‹ Back") }
}
