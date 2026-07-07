package com.sumeet.cadence.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sumeet.cadence.ui.theme.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement

// ─────────────────────────────────────────────────────────────────────────────
// TrendBadge — pill with ↑/↓ arrow, positive = success, negative = danger
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun TrendBadge(text: String, positive: Boolean) {
    val colors    = LocalAppColors.current
    val typo      = LocalAppTypography.current
    val bgColor   = if (positive) colors.success.copy(alpha = 0.12f) else colors.danger.copy(alpha = 0.12f)
    val textColor = if (positive) colors.success else colors.danger
    val arrow     = if (positive) "↑" else "↓"

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(Radius.full))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text  = "$arrow $text",
            style = typo.caption.copy(color = textColor, fontWeight = FontWeight.SemiBold)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// EyebrowSection — ALL-CAPS section label with optional right-side action
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun EyebrowSection(
    label: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {}
) {
    val colors = LocalAppColors.current
    val typo   = LocalAppTypography.current

    Row(
        modifier              = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screen, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(
            text  = label.uppercase(),
            style = typo.eyebrow.copy(color = colors.textMuted)
        )
        if (action != null) {
            Text(
                text     = action,
                style    = typo.labelMedium.copy(color = colors.primary),
                modifier = Modifier.clickable { onAction() }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// AppDivider — A visual separator (inset line for neumorphic, regular for dark)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun AppDivider(modifier: Modifier = Modifier) {
    val isNeum = LocalIsNeumorphic.current
    val colors = LocalAppColors.current

    if (isNeum) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.md)
                .height(2.dp)
                .neumorphicInset(radius = 1.dp)
        )
    } else {
        androidx.compose.material3.HorizontalDivider(
            modifier = modifier.padding(vertical = Spacing.md),
            color = colors.outline.copy(alpha = 0.5f)
        )
    }
}
