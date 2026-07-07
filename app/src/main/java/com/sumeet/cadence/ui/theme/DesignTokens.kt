package com.sumeet.cadence.ui.theme

import androidx.compose.ui.unit.dp

// ─────────────────────────────────────────────────────────────────────────────
// Spacing System — use ONLY these values, no raw dp in screens
// ─────────────────────────────────────────────────────────────────────────────

object Spacing {
    val xs   = 4.dp
    val sm   = 8.dp
    val md   = 12.dp
    val lg   = 16.dp
    val xl   = 20.dp
    val xxl  = 24.dp
    val xxxl = 32.dp
    val screen = 20.dp  // horizontal screen padding (both themes)
}

// ─────────────────────────────────────────────────────────────────────────────
// Corner Radius System
// ─────────────────────────────────────────────────────────────────────────────

object Radius {
    val sm   = 8.dp    // chips, badges, small elements
    val md   = 12.dp   // inner cards, list items
    val lg   = 16.dp   // main cards
    val xl   = 20.dp   // hero cards (current block)
    val xxl  = 24.dp   // bottom sheet, large modals
    val full = 50.dp   // pills, circular buttons
}

// ─────────────────────────────────────────────────────────────────────────────
// Animation Contracts
// ─────────────────────────────────────────────────────────────────────────────

object Motion {
    // Durations (ms)
    const val fast   = 120   // micro-interactions (checkbox, chip select)
    const val normal = 220   // card transitions, bottom nav indicator
    const val slow   = 350   // screen enter, hero card expand
    const val timer  = 1000  // progress ring sweep, number count-up
}
