package com.sumeet.cadence.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumeet.cadence.ui.theme.*

// ─────────────────────────────────────────────────────────────────────────────
// Category color resolver — reads from AppColors (theme-aware)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun categoryColor(category: String?): Color {
    val colors = LocalAppColors.current
    return when (category?.lowercase()) {
        "study"    -> colors.catStudy
        "fitness"  -> colors.catFitness
        "sport"    -> colors.catSport
        "health"   -> colors.catHealth
        "skill"    -> colors.catSkill
        "dev"      -> colors.catDev
        // Legacy mappings
        "work"     -> colors.catDev
        "learning" -> colors.catStudy
        "personal" -> colors.catSkill
        else       -> colors.textMuted
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// CategoryDot — small filled circle
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun CategoryDot(category: String?, size: Dp = 8.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(categoryColor(category))
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// CategoryChip — pill with dot + ALL CAPS label
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun CategoryChip(category: String?) {
    if (category.isNullOrBlank()) return
    val color = categoryColor(category)
    val typo  = LocalAppTypography.current

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(Radius.full))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CategoryDot(category, 5.dp)
        Text(
            text  = category.uppercase(),
            style = typo.caption.copy(
                color       = color,
                letterSpacing = 0.5.sp,
                fontWeight  = FontWeight.SemiBold
            )
        )
    }
}
