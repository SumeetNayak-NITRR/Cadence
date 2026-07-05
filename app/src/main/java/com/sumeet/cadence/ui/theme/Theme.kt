package com.sumeet.cadence.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

data class CadenceColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val shadowTop: Color,
    val shadowBottom: Color,
    val primary: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

val cadenceLightColors = CadenceColors(
    isDark = false,
    background = LightBackground,
    surface = LightSurface,
    shadowTop = LightShadowTop,
    shadowBottom = LightShadowBottom,
    primary = ColPrimaryAccent_,
    success = ColSuccess_,
    warning = ColWarning_,
    danger = ColDanger_,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary
)

val cadenceDarkColors = CadenceColors(
    isDark = true,
    background = DarkBackground,
    surface = DarkSurface,
    shadowTop = DarkShadowTop,
    shadowBottom = DarkShadowBottom,
    primary = ColPrimaryAccent_,
    success = ColSuccess_,
    warning = ColWarning_,
    danger = ColDanger_,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary
)

val LocalCadenceColors = staticCompositionLocalOf { cadenceDarkColors }

@Composable
fun TrackerTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    
    val colors = if (isDark) cadenceDarkColors else cadenceLightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colors.background.toArgb()
            window.navigationBarColor = colors.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalCadenceColors provides colors) {
        MaterialTheme(content = content)
    }
}