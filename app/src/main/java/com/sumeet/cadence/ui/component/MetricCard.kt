package com.sumeet.cadence.ui.component

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sumeet.cadence.ui.theme.*
import kotlinx.coroutines.delay
import androidx.compose.material3.Text

/**
 * Premium stat display card.
 *
 * Eyebrow:    10sp SemiBold ALL-CAPS, textMuted, 1.5sp letter-spacing
 * Main value: 36sp Bold, textPrimary, negative letter-spacing (premium feel)
 *             Animates from "0" → real value on composition
 * Unit:       14sp Medium, textSecondary, inline right of number
 * Trend:      optional pill badge below
 */
@Composable
fun MetricCard(
    eyebrow: String,
    value: String,
    unit: String = "",
    trend: String? = null,
    trendPositive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val typo   = LocalAppTypography.current
    val colors = LocalAppColors.current

    AppCard(modifier = modifier) {
        // Eyebrow label
        Text(
            text  = eyebrow.uppercase(),
            style = typo.eyebrow.copy(color = colors.textMuted)
        )
        Spacer(Modifier.height(Spacing.sm))

        // Number + unit inline
        Row(verticalAlignment = Alignment.Bottom) {
            var show by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { delay(100); show = true }

            AnimatedContent(
                targetState = show,
                transitionSpec = {
                    slideInVertically { it } togetherWith slideOutVertically { -it }
                },
                label = "metricValue"
            ) { visible ->
                Text(
                    text  = if (visible) value else "0",
                    style = typo.displayLarge.copy(color = colors.textPrimary)
                )
            }

            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text     = unit,
                    style    = typo.bodyMedium.copy(color = colors.textSecondary),
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
        }

        // Trend badge
        if (trend != null) {
            Spacer(Modifier.height(Spacing.xs))
            TrendBadge(text = trend, positive = trendPositive)
        }
    }
}
