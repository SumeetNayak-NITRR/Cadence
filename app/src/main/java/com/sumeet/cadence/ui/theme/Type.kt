package com.sumeet.cadence.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.sumeet.cadence.R

// Download Inter from fonts.google.com → place in app/src/main/res/font/
// Files: inter_regular.ttf, inter_medium.ttf, inter_semibold.ttf, inter_bold.ttf
val InterFamily = FontFamily(
    Font(resId = R.font.inter_regular,  weight = FontWeight.Normal),
    Font(resId = R.font.inter_medium,   weight = FontWeight.Medium),
    Font(resId = R.font.inter_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.inter_bold,     weight = FontWeight.Bold),
)

// Download JetBrains Mono from fonts.google.com → place in app/src/main/res/font/
// Files: jetbrainsmono_regular.ttf, jetbrainsmono_medium.ttf
val JetBrainsMonoFamily = FontFamily(
    Font(resId = R.font.jetbrainsmono_regular, weight = FontWeight.Normal),
    Font(resId = R.font.jetbrainsmono_medium,  weight = FontWeight.Medium),
)