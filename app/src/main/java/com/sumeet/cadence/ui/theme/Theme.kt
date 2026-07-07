package com.sumeet.cadence.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val m3DarkScheme = darkColorScheme(
    primary        = M3DarkColors.Primary,
    background     = M3DarkColors.Background,
    surface        = M3DarkColors.Surface1,
    onSurface      = M3DarkColors.TextPrimary,
    onBackground   = M3DarkColors.TextPrimary,
)

private val m3LightScheme = lightColorScheme(
    primary        = NeumorphicColors.Primary,
    background     = NeumorphicColors.Background,
    surface        = NeumorphicColors.Surface,
    onSurface      = NeumorphicColors.TextPrimary,
    onBackground   = NeumorphicColors.TextPrimary,
    secondary      = NeumorphicColors.PrimaryLight,
    tertiary       = NeumorphicColors.Primary,
)

@Composable
fun TrackerTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        "light" -> false
        "dark"  -> true
        else    -> isSystemInDarkTheme()
    }

    val appColors  = if (isDark) darkAppColors else lightAppColors
    val isNeum     = !isDark
    val m3Scheme   = if (isDark) m3DarkScheme  else m3LightScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            var ctx = view.context
            while (ctx is android.content.ContextWrapper) {
                if (ctx is Activity) break
                ctx = ctx.baseContext
            }
            
            (ctx as? Activity)?.window?.let { window ->
                window.statusBarColor     = appColors.background.toArgb()
                window.navigationBarColor = appColors.background.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars     = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalAppColors     provides appColors,
        LocalIsNeumorphic  provides isNeum,
        LocalAppTypography provides cadenceTypography,
        // Legacy: keep LocalCadenceColors working for existing composables
        LocalCadenceColors provides if (isDark) cadenceDarkColors else cadenceLightColors,
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            content     = content
        )
    }
}

// ─── Legacy CadenceColors kept for backward compatibility ─────────────────────
// Existing screens reference LocalCadenceColors. They will be migrated
// screen-by-screen to use LocalAppColors instead.

data class CadenceColors(
    val isDark:        Boolean,
    val background:    androidx.compose.ui.graphics.Color,
    val surface:       androidx.compose.ui.graphics.Color,
    val shadowTop:     androidx.compose.ui.graphics.Color,
    val shadowBottom:  androidx.compose.ui.graphics.Color,
    val primary:       androidx.compose.ui.graphics.Color,
    val success:       androidx.compose.ui.graphics.Color,
    val warning:       androidx.compose.ui.graphics.Color,
    val danger:        androidx.compose.ui.graphics.Color,
    val textPrimary:   androidx.compose.ui.graphics.Color,
    val textSecondary: androidx.compose.ui.graphics.Color,
)

val cadenceLightColors = CadenceColors(
    isDark        = false,
    background    = NeumorphicColors.Background,
    surface       = NeumorphicColors.Surface,
    shadowTop     = NeumorphicColors.ShadowLight,
    shadowBottom  = NeumorphicColors.ShadowDark,
    primary       = NeumorphicColors.Primary,
    success       = NeumorphicColors.Success,
    warning       = NeumorphicColors.Warning,
    danger        = NeumorphicColors.Danger,
    textPrimary   = NeumorphicColors.TextPrimary,
    textSecondary = NeumorphicColors.TextSecondary,
)

val cadenceDarkColors = CadenceColors(
    isDark        = true,
    background    = M3DarkColors.Background,
    surface       = M3DarkColors.Surface1,
    shadowTop     = M3DarkColors.Surface2,
    shadowBottom  = M3DarkColors.Background,
    primary       = M3DarkColors.Primary,
    success       = M3DarkColors.Success,
    warning       = M3DarkColors.Warning,
    danger        = M3DarkColors.Danger,
    textPrimary   = M3DarkColors.TextPrimary,
    textSecondary = M3DarkColors.TextSecondary,
)

val LocalCadenceColors = androidx.compose.runtime.staticCompositionLocalOf { cadenceDarkColors }