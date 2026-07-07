package com.sumeet.cadence.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────────────────────
// Unified Token Interface — used everywhere in the app
// ─────────────────────────────────────────────────────────────────────────────

@Immutable
data class AppColors(
    val background:     Color,
    val surface:        Color,
    val surfaceHigh:    Color,
    val primary:        Color,
    val primaryPale:    Color,
    val onPrimary:      Color,
    val textPrimary:    Color,
    val textSecondary:  Color,
    val textMuted:      Color,
    val warning:        Color,
    val danger:         Color,
    val success:        Color,
    val outline:        Color,
    val catStudy:       Color,
    val catFitness:     Color,
    val catSport:       Color,
    val catHealth:      Color,
    val catSkill:       Color,
    val catDev:         Color,
    val isDark:         Boolean,
)

val lightAppColors = AppColors(
    background    = NeumorphicColors.Background,
    surface       = NeumorphicColors.Surface,       // Same as background — elevation is shadow-only
    surfaceHigh   = NeumorphicColors.SurfaceInset,  // Used for inset areas
    primary       = NeumorphicColors.Primary,
    primaryPale   = NeumorphicColors.PrimaryPale,
    onPrimary     = NeumorphicColors.OnPrimary,
    textPrimary   = NeumorphicColors.TextPrimary,
    textSecondary = NeumorphicColors.TextSecondary,
    textMuted     = NeumorphicColors.TextMuted,
    warning       = NeumorphicColors.Warning,
    danger        = NeumorphicColors.Danger,
    success       = NeumorphicColors.Success,
    outline       = NeumorphicColors.BorderSubtle,
    catStudy      = NeumorphicColors.CatStudy,
    catFitness    = NeumorphicColors.CatFitness,
    catSport      = NeumorphicColors.CatSport,
    catHealth     = NeumorphicColors.CatHealth,
    catSkill      = NeumorphicColors.CatSkill,
    catDev        = NeumorphicColors.CatDev,
    isDark        = false,
)

val darkAppColors = AppColors(
    background    = M3DarkColors.Background,
    surface       = M3DarkColors.Surface1,
    surfaceHigh   = M3DarkColors.Surface2,
    primary       = M3DarkColors.Primary,
    primaryPale   = M3DarkColors.PrimaryPale,
    onPrimary     = M3DarkColors.OnPrimary,
    textPrimary   = M3DarkColors.TextPrimary,
    textSecondary = M3DarkColors.TextSecondary,
    textMuted     = M3DarkColors.TextMuted,
    warning       = M3DarkColors.Warning,
    danger        = M3DarkColors.Danger,
    success       = M3DarkColors.Success,
    outline       = M3DarkColors.OutlineVariant,
    catStudy      = M3DarkColors.CatStudy,
    catFitness    = M3DarkColors.CatFitness,
    catSport      = M3DarkColors.CatSport,
    catHealth     = M3DarkColors.CatHealth,
    catSkill      = M3DarkColors.CatSkill,
    catDev        = M3DarkColors.CatDev,
    isDark        = true,
)

val LocalAppColors = staticCompositionLocalOf { darkAppColors }
val LocalIsNeumorphic = staticCompositionLocalOf { false }
