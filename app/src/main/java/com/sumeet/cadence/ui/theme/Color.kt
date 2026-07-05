package com.sumeet.cadence.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────────────────────
// Color Definitions
// ─────────────────────────────────────────────────────────────────────────────

// Shared Accents (From Mockup)
val ColPrimaryAccent_ = Color(0xFF0A9396)   // Teal / Cyan
val ColSuccess_ = Color(0xFF94D2BD)         // Light Mint
val ColWarning_ = Color(0xFFEE9B00)         // Orange
val ColDanger_ = Color(0xFFAE2012)          // Red

// Light Theme (Neomorphism)
val LightBackground = Color(0xFFF1F4F8)
val LightSurface = Color(0xFFF1F4F8)       // Same as BG for Neumorphism
val LightShadowTop = Color(0xFFFFFFFF)
val LightShadowBottom = Color(0xFFC7D6E0)
val LightTextPrimary = Color(0xFF2D3748)
val LightTextSecondary = Color(0xFF718096)

// Dark Theme (Material 3)
val DarkBackground = Color(0xFF0F1216)
val DarkSurface = Color(0xFF1A1D21)
val DarkShadowTop = Color(0xFF22262B)      // Not heavily used, but for edge highlights
val DarkShadowBottom = Color(0xFF000000)
val DarkTextPrimary = Color(0xFFFFFFFF)
val DarkTextSecondary = Color(0xFFA0AEC0)

// ─────────────────────────────────────────────────────────────────────────────
// Dynamic Global Colors (Reactive to Theme)
// ─────────────────────────────────────────────────────────────────────────────

val ColBackground: Color
    @Composable get() = LocalCadenceColors.current.background

val ColSurface: Color
    @Composable get() = LocalCadenceColors.current.surface

val ColPrimaryAccent: Color
    @Composable get() = LocalCadenceColors.current.primary

val ColSuccess: Color
    @Composable get() = LocalCadenceColors.current.success

val ColWarning: Color
    @Composable get() = LocalCadenceColors.current.warning

val ColDanger: Color
    @Composable get() = LocalCadenceColors.current.danger

val TextPrimary: Color
    @Composable get() = LocalCadenceColors.current.textPrimary

val TextSecondary: Color
    @Composable get() = LocalCadenceColors.current.textSecondary

// Category colors mapping (vibrant against black)
fun categoryColor(cat: String?, isDark: Boolean): Color = when (cat?.lowercase()) {
    "work" -> Color(0xFF2979FF)
    "learning" -> Color(0xFFD500F9)
    "health" -> Color(0xFF00E676)
    "personal" -> Color(0xFFFFC400)
    else -> ColPrimaryAccent_
}