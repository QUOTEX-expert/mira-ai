package com.mira.companion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MiraColors = darkColorScheme(
    primary = Color(0xFFB78CFF),
    onPrimary = Color(0xFF211432),
    secondary = Color(0xFFFF85C8),
    tertiary = Color(0xFF8FE8F5),
    background = Color(0xFF100B1C),
    surface = Color(0xFF1B142A),
    surfaceVariant = Color(0xFF302440),
    onBackground = Color(0xFFFFF9FF),
    onSurface = Color(0xFFFFF9FF),
    onSurfaceVariant = Color(0xFFD0C4DB),
)

@Composable
fun MiraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MiraColors, content = content)
}
