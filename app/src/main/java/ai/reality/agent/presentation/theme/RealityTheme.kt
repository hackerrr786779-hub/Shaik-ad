package ai.reality.agent.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import ai.reality.agent.data.preferences.SettingsRepository
import ai.reality.agent.data.preferences.ThemePreference

private val Midnight = Color(0xFF11131A)
private val SurfaceDark = Color(0xFF1A1D27)
private val Violet = Color(0xFF9B8CFF)
private val Teal = Color(0xFF64D8CB)

@Composable
fun RealityTheme(settings: SettingsRepository, content: @Composable () -> Unit) {
    val appSettings by settings.settings.collectAsState()
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = when (appSettings.theme) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
    }
    val colors = if (dark) {
        darkColorScheme(
            primary = Violet,
            secondary = Teal,
            background = Midnight,
            surface = SurfaceDark,
            onBackground = Color(0xFFF3F2F9),
            onSurface = Color(0xFFF3F2F9),
            error = Color(0xFFFF8A80),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF5546A8),
            secondary = Color(0xFF087F73),
            background = Color(0xFFF7F6FC),
            surface = Color.White,
        )
    }
    MaterialTheme(colorScheme = colors, content = content)
}
