package com.sumeet.cadence.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// ─────────────────────────────────────────────────────────────────────────────
// AppTheme Definition & Available Themes
// ─────────────────────────────────────────────────────────────────────────────

data class AppTheme(
    val id: String,
    val name: String,
    val primary: Color,
    val surface: Color,
    val background: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

val ThemeAurora = AppTheme(
    id = "aurora",
    name = "Aurora Dark",
    primary = ColPrimaryAccent,
    surface = ColSurface,
    background = ColBackground,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary
)

val AllThemes = listOf(ThemeAurora)

// ─────────────────────────────────────────────────────────────────────────────
// Theme Implementation
// ─────────────────────────────────────────────────────────────────────────────

private val AppColorScheme = darkColorScheme(
    primary = ColPrimaryAccent,
    onPrimary = ColBackground,
    secondary = ColSuccess,
    onSecondary = ColBackground,
    tertiary = ColNeutralHighlight,
    onTertiary = ColBackground,
    background = ColBackground,
    onBackground = TextPrimary,
    surface = ColSurface,
    onSurface = TextPrimary,
    error = ColError,
    onError = TextPrimary
)

@Composable
fun TrackerTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = ColBackground.toArgb()
            window.navigationBarColor = ColBackground.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = AppColorScheme,
        content = content
    )
}