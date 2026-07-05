package com.sumeet.cadence.ui.theme

import androidx.compose.ui.graphics.Color

val Background    = Color(0xFF0D0D0D)
val Surface       = Color(0xFF131313)
val Raised        = Color(0xFF1B1B1B)
val Border        = Color(0xFF1E1E1E)
val TextPrimary   = Color(0xFFE6E6E6)
val TextSecondary = Color(0xFF666666)
val TextFaint     = Color(0xFF2A2A2A)

val Accent  = Color(0xFF4D8EFF)
val Green   = Color(0xFF22C55E)
val Orange  = Color(0xFFF97316)
val Amber   = Color(0xFFF59E0B)
val Purple  = Color(0xFFA78BFA)
val Cyan    = Color(0xFF06B6D4)
val Red     = Color(0xFFEF4444)

val CategoryColors = mapOf(
    "study"   to Accent,
    "fitness" to Green,
    "sport"   to Orange,
    "health"  to Amber,
    "skill"   to Purple,
    "dev"     to Cyan,
)

fun categoryColor(category: String): Color =
    CategoryColors[category.lowercase()] ?: Accent