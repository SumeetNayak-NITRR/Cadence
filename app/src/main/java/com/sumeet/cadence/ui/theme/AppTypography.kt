package com.sumeet.cadence.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sumeet.cadence.R

// ─────────────────────────────────────────────────────────────────────────────
// Poppins Font Family
// Loaded via downloadable fonts — see res/font/poppins_*.xml
// ─────────────────────────────────────────────────────────────────────────────

val PoppinsFamily = FontFamily(
    Font(resId = R.font.poppins_regular,  weight = FontWeight.Normal),
    Font(resId = R.font.poppins_medium,   weight = FontWeight.Medium),
    Font(resId = R.font.poppins_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.poppins_bold,     weight = FontWeight.Bold),
)

// Keep Inter for compatibility with existing components during migration
val InterFamily = PoppinsFamily  // Re-alias so existing code compiles unchanged

// ─────────────────────────────────────────────────────────────────────────────
// Type Scale — 10 styles only, no free-form sizes anywhere in the app
// ─────────────────────────────────────────────────────────────────────────────

data class AppTypography(
    val displayLarge:  TextStyle,  // 36sp Bold  — big stat numbers
    val displayMedium: TextStyle,  // 28sp Bold  — screen titles
    val headingLarge:  TextStyle,  // 22sp SemiBold
    val headingMedium: TextStyle,  // 18sp SemiBold
    val bodyLarge:     TextStyle,  // 16sp Regular
    val bodyMedium:    TextStyle,  // 14sp Regular
    val labelLarge:    TextStyle,  // 13sp Medium
    val labelMedium:   TextStyle,  // 12sp Medium
    val caption:       TextStyle,  // 11sp Regular
    val eyebrow:       TextStyle,  // 10sp SemiBold ALL CAPS, 1.5sp tracking
    val monoNumbers:   TextStyle,  // 14sp Medium tnum feature
)

val cadenceTypography = AppTypography(
    displayLarge  = TextStyle(fontFamily = PoppinsFamily, fontWeight = FontWeight.Bold,     fontSize = 36.sp, letterSpacing = (-0.5).sp),
    displayMedium = TextStyle(fontFamily = PoppinsFamily, fontWeight = FontWeight.Bold,     fontSize = 28.sp, letterSpacing = (-0.3).sp),
    headingLarge  = TextStyle(fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, letterSpacing = (-0.2).sp),
    headingMedium = TextStyle(fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    bodyLarge     = TextStyle(fontFamily = PoppinsFamily, fontWeight = FontWeight.Normal,   fontSize = 16.sp),
    bodyMedium    = TextStyle(fontFamily = PoppinsFamily, fontWeight = FontWeight.Normal,   fontSize = 14.sp, letterSpacing = 0.sp),
    labelLarge    = TextStyle(fontFamily = PoppinsFamily, fontWeight = FontWeight.Medium,   fontSize = 13.sp),
    labelMedium   = TextStyle(fontFamily = PoppinsFamily, fontWeight = FontWeight.Medium,   fontSize = 12.sp),
    caption       = TextStyle(fontFamily = PoppinsFamily, fontWeight = FontWeight.Normal,   fontSize = 11.sp, letterSpacing = 0.3.sp),
    eyebrow       = TextStyle(fontFamily = PoppinsFamily, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 1.5.sp),
    monoNumbers   = TextStyle(fontFamily = PoppinsFamily, fontWeight = FontWeight.Medium,   fontSize = 14.sp, letterSpacing = 0.sp),
)

val LocalAppTypography = staticCompositionLocalOf { cadenceTypography }

// Legacy aliases for existing composables — will clean up screen-by-screen
// These allow old code to compile while we migrate
val AppTypo get() = cadenceTypography
