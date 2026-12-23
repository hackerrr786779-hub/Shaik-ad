package com.everythinghumsafar.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HumsafarColors = darkColorScheme(
    primary = Color(0xFF9B8CFF),
    onPrimary = Color(0xFF17132E),
    secondary = Color(0xFF55D6D0),
    background = Color(0xFF0A1020),
    surface = Color(0xFF151F33),
    onBackground = Color(0xFFF7F7FC),
    onSurface = Color(0xFFF7F7FC)
)

@Composable
fun EverythingHumsafarTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = HumsafarColors, content = content)
}
