package com.sumeet.cadence.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sumeet.cadence.ui.theme.LocalAppColors
import com.sumeet.cadence.ui.theme.Motion

/**
 * Circular progress ring — used in two sizes:
 *   Large (240dp, 14dp stroke) — Focus screen hero
 *   Small (56dp, 6dp stroke)  — Current block card
 *
 * Progress animates from 0 → value over 1000ms on first composition.
 * Track: primary.copy(0.12f)
 * Arc:   primary color, StrokeCap.Round
 */
@Composable
fun CircularProgressRing(
    progress: Float,            // 0f–1f
    size: Dp,
    strokeWidth: Dp = 10.dp,
    color: Color = LocalAppColors.current.primary,
    trackColor: Color = LocalAppColors.current.primary.copy(alpha = 0.12f),
    content: @Composable () -> Unit = {}
) {
    val animProgress by animateFloatAsState(
        targetValue   = progress.coerceIn(0f, 1f),
        animationSpec = tween(Motion.timer, easing = FastOutSlowInEasing),
        label         = "ringProgress"
    )

    // Pulsing effect
    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition()
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.8f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    Box(
        modifier          = Modifier.size(size),
        contentAlignment  = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke   = strokeWidth.toPx()
            val diameter = size.toPx() - stroke
            val topLeft  = Offset(stroke / 2f, stroke / 2f)
            val arcSize  = Size(diameter, diameter)

            // Track ring
            drawArc(
                color      = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter  = false,
                style      = Stroke(stroke, cap = StrokeCap.Round),
                topLeft    = topLeft,
                size       = arcSize
            )

            // Outer glow if color is primary
            if (progress > 0) {
                drawArc(
                    brush = androidx.compose.ui.graphics.Brush.sweepGradient(
                        colors = listOf(color.copy(alpha = 0f), color.copy(alpha = glowAlpha), color.copy(alpha = 0f)),
                        center = androidx.compose.ui.geometry.Offset(size.toPx()/2, size.toPx()/2)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animProgress,
                    useCenter  = false,
                    style      = Stroke(stroke * 2.5f, cap = StrokeCap.Round),
                    topLeft    = topLeft,
                    size       = arcSize
                )
            }

            // Progress arc
            drawArc(
                color      = color,
                startAngle = -90f,
                sweepAngle = 360f * animProgress,
                useCenter  = false,
                style      = Stroke(stroke, cap = StrokeCap.Round),
                topLeft    = topLeft,
                size       = arcSize
            )
        }
        content()
    }
}
