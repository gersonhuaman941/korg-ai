package com.musicstyleai.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val MusicDarkColors = darkColorScheme(
    primary = AccentBlue,
    onPrimary = TextPrimary,
    secondary = AccentCyan,
    onSecondary = Midnight,
    tertiary = AccentPurple,
    background = Midnight,
    onBackground = TextPrimary,
    surface = Panel,
    onSurface = TextPrimary,
    surfaceVariant = PanelRaised,
    onSurfaceVariant = TextSecondary,
    outline = DividerDark,
    error = Danger
)

@Composable
fun MusicStyleAITheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MusicDarkColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
