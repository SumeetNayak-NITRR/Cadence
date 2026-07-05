package com.sumeet.cadence.ui.theme

import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────────────────────
// Core Palette (Deep Teal / Ocean Dark)
// ─────────────────────────────────────────────────────────────────────────────

val ColBackground = Color(0xFF001219)
val ColSurface = Color(0xFF005F73)
val ColPrimaryAccent = Color(0xFF0A9396)

val ColSuccess = Color(0xFF94D2BD)
val ColNeutralHighlight = Color(0xFFE9D8A6)
val ColWarning = Color(0xFFEE9B00)
val ColHighPriority = Color(0xFFCA6702)
val ColError = Color(0xFFBB3E03)
val ColCritical = Color(0xFFAE2012)
val ColEmergency = Color(0xFF9B2226)

// Typography Colors
val TextPrimary = Color(0xFFF8F9FA) // Soft white for readability on dark backgrounds
val TextSecondary = ColNeutralHighlight.copy(alpha = 0.7f) // Subdued neutral

// ─────────────────────────────────────────────────────────────────────────────
// Shared category colors (Mapped to the new palette)
// ─────────────────────────────────────────────────────────────────────────────

val CategoryColors = mapOf(
    "study"   to ColPrimaryAccent,
    "dev"     to ColSuccess,
    "fitness" to ColWarning,
    "sport"   to ColHighPriority,
    "health"  to ColSuccess,
    "skill"   to ColNeutralHighlight,
    "work"    to ColPrimaryAccent,
    "other"   to ColNeutralHighlight,
)

fun categoryColor(category: String): Color =
    CategoryColors[category.lowercase()] ?: ColPrimaryAccent

// Legacy aliases for backward compatibility during refactor
val Accent = ColPrimaryAccent
val Background = ColBackground
val SurfaceRaised = ColSurface
val Border = ColSurface.copy(alpha = 0.5f)