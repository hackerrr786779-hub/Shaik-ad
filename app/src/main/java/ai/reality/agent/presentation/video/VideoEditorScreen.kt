package ai.reality.agent.presentation.video

import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import ai.reality.agent.presentation.shared.BackButton
import ai.reality.agent.presentation.shared.ScreenScaffold

@Composable
fun VideoEditorScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var selectedVideo by remember { mutableStateOf<Uri?>(null) }
    var durationMs by remember { mutableFloatStateOf(0f) }
    var trimStart by remember { mutableFloatStateOf(0f) }
    var trimEnd by remember { mutableFloatStateOf(1f) }
    var playing by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<VideoView?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            selectedVideo = uri
            trimStart = 0f
            trimEnd = 1f
            playing = false
        }
    }
    ScreenScaffold(title = "Video Editor", navigationIcon = { BackButton(onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text("PREVIEW", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    AndroidView(
                        modifier = Modifier.fillMaxWidth().height(210.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
                        factory = { VideoView(it).also { view -> player = view } },
                        update = { view ->
                            if (selectedVideo != null && view.tag != selectedVideo) {
                                view.setVideoURI(selectedVideo)
                                view.tag = selectedVideo
                                view.setOnPreparedListener { media ->
                                    durationMs = media.duration.coerceAtLeast(0).toFloat()
                                    media.isLooping = true
                                    if (playing) view.start()
                                }
                            }
                            if (playing && selectedVideo != null && !view.isPlaying) view.start()
                            if (!playing && view.isPlaying) view.pause()
                        },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        Button(onClick = { if (selectedVideo == null) picker.launch(arrayOf("video/*")) else playing = !playing }) {
                            Text(if (selectedVideo == null) "Choose video" else if (playing) "Pause" else "Play")
                        }
                        OutlinedButton(onClick = { playing = false; player?.seekTo(0) }, enabled = selectedVideo != null) { Text("Restart") }
                    }
                }
            }
            Text("TIMELINE", style = MaterialTheme.typography.labelLarge)
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text(selectedVideo?.lastPathSegment ?: "No video selected", style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    if (selectedVideo == null) Text("Choose a video to load it into the preview.")
                    else {
                        Text("Trim start: " + (trimStart * 100).toInt() + "%")
                        Slider(value = trimStart, onValueChange = { trimStart = it.coerceAtMost(trimEnd) })
                        Text("Trim end: " + (trimEnd * 100).toInt() + "%")
                        Slider(value = trimEnd, onValueChange = { trimEnd = it.coerceAtLeast(trimStart) })
                        Text("Source length: " + (durationMs / 1000f) + " seconds", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text("EDITING TOOLS", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolPill("Split · planned")
                ToolPill("Keyframes · core ready")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolPill("Audio · planned")
                ToolPill("Effects · planned")
            }
            Text("Preview works on this device. Trim values are a UI prototype; export, split, effects and audio rendering are not connected yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    DisposableEffect(Unit) {
        onDispose { player?.stopPlayback(); player = null }
    }
}

@Composable
private fun ToolPill(label: String) {
    Card(shape = RoundedCornerShape(50)) { Text(label, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) }
}
