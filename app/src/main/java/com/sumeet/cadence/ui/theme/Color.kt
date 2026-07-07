package com.sumeet.cadence.ui.theme

import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────────────────────
// Premium Light Palette (iOS/Clean minimal aesthetic)
// ─────────────────────────────────────────────────────────────────────────────

object NeumorphicColors {
    // ── Surfaces ────────────────────────────────────────────────────────────
    // CRITICAL: Background == Surface. Depth is ONLY created by shadows.
    val Background    = Color(0xFFE8E8EC) // Cool neutral grey canvas
    val Surface       = Color(0xFFE8E8EC) // Cards match background exactly
    val SurfaceInset  = Color(0xFFDADADF) // Slightly darker for recessed areas

    // ── Shadow System (Soft-UI dual shadow) ─────────────────────────────────
    val ShadowLight   = Color(0xFFFFFFFF) // Pure white — top-left highlight
    val ShadowDark    = Color(0xFFC0C0C6) // Cool grey — bottom-right depth

    // ── Brand / Accent ───────────────────────────────────────────────────────
    // Matches the teal/mint accent from the reference image
    val Primary       = Color(0xFF2EC4A9) // Teal-mint (same as reference clock ring)
    val PrimaryLight  = Color(0xFF5DD6C3)
    val PrimaryPale   = Color(0xFFD4F5F0) // Very pale teal tint for chips
    val OnPrimary     = Color(0xFFFFFFFF)

    // ── Text ─────────────────────────────────────────────────────────────────
    val TextPrimary   = Color(0xFF2C2C34) // Deep charcoal — high contrast on grey
    val TextSecondary = Color(0xFF7A7A8C) // Muted grey-purple
    val TextMuted     = Color(0xFFAAAAAC) // Barely visible — captions, labels

    // ── Semantic ─────────────────────────────────────────────────────────────
    val Warning       = Color(0xFFFF9500)
    val WarningPale   = Color(0xFFFFF4E5)
    val Danger        = Color(0xFFFF3B30)
    val DangerPale    = Color(0xFFFFEBEA)
    val Success       = Color(0xFF2EC4A9) // Use teal as success
    val SuccessPale   = Color(0xFFD4F5F0)

    // ── Category colors ───────────────────────────────────────────────────────
    val CatStudy      = Color(0xFF5856D6) // Indigo
    val CatFitness    = Color(0xFF2EC4A9) // Teal
    val CatSport      = Color(0xFFFF9500) // Orange
    val CatHealth     = Color(0xFFFF2D55) // Pink
    val CatSkill      = Color(0xFF007AFF) // Blue
    val CatDev        = Color(0xFF5AC8FA) // Sky

    // ── Borders ───────────────────────────────────────────────────────────────
    val BorderSubtle  = Color(0xFFD8D8DC)
}

// ─────────────────────────────────────────────────────────────────────────────
// Premium Dark Palette (OLED/Deep Midnight aesthetic)
// ─────────────────────────────────────────────────────────────────────────────

object M3DarkColors {
    // Surfaces (Deep black and sleek greys)
    val Background    = Color(0xFF000000) // Pure OLED black
    val Surface1      = Color(0xFF1C1C1E) // Elevated dark grey
    val Surface2      = Color(0xFF2C2C2E)
    val Surface3      = Color(0xFF3A3A3C)
    val SurfaceTint   = Color(0xFF0A84FF)

    // Brand
    val Primary       = Color(0xFF0A84FF) // Vibrant dark mode blue
    val PrimaryDim    = Color(0xFF0066D6)
    val PrimaryPale   = Color(0xFF00224A)
    val OnPrimary     = Color(0xFFFFFFFF)

    // Text
    val TextPrimary   = Color(0xFFF2F2F7) // Soft white
    val TextSecondary = Color(0xFFA1A1AA) // Zinc 400
    val TextMuted     = Color(0xFF52525B) // Zinc 600
    val TextDisabled  = Color(0xFF3F3F46)

    // Semantic
    val Warning       = Color(0xFFFF9F0A)
    val WarningPale   = Color(0xFF4D2C00)
    val Danger        = Color(0xFFFF453A)
    val DangerPale    = Color(0xFF4A0002)
    val Success       = Color(0xFF32D74B)
    val SuccessPale   = Color(0xFF003810)

    // Outline / dividers
    val Outline        = Color(0xFF38383A)
    val OutlineVariant = Color(0xFF2C2C2E)

    // Category colors (Vibrant against dark background)
    val CatStudy      = Color(0xFF5E5CE6) // Indigo
    val CatFitness    = Color(0xFF32D74B) // Green
    val CatSport      = Color(0xFFFF9F0A) // Orange
    val CatHealth     = Color(0xFFFF375F) // Pink
    val CatSkill      = Color(0xFF0A84FF) // Blue
    val CatDev        = Color(0xFF64D2FF) // Teal
}

// ─────────────────────────────────────────────────────────────────────────────
// Legacy Aliases — allowed for compatibility during theme migration
// ─────────────────────────────────────────────────────────────────────────────

val ColPrimaryAccent = M3DarkColors.Primary
val ColWarning       = M3DarkColors.Warning
