package com.sumeet.cadence.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary          = Accent,
    onPrimary        = Background,
    secondary        = Green,
    onSecondary      = Background,
    tertiary         = Purple,
    background       = Background,
    onBackground     = TextPrimary,
    surface          = Surface,
    onSurface        = TextPrimary,
    surfaceVariant   = Raised,
    onSurfaceVariant = TextSecondary,
    outline          = Border,
    error            = Red,
    onError          = Background,
)

@Composable
fun TrackerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}