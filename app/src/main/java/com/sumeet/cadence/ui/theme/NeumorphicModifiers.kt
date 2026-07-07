package com.sumeet.cadence.ui.theme

import android.graphics.BlurMaskFilter
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip

// ─────────────────────────────────────────────────────────────────────────────
// Neumorphic Shadow System — Light Mode Visual Identity
//
// The KEY RULE of neumorphism:
//   1. Surface color == Background color (cards are invisible without shadows)
//   2. White shadow on top-left = highlight (light source from top-left)
//   3. Dark shadow on bottom-right = depth
//   4. Shadows must extend OUTSIDE the element bounds — use padding to make room
//
// HOW THIS WORKS in Compose:
//   drawBehind draws in the composable's coordinate space.
//   Drawing at negative coords (e.g. -10, -10) draws in the parent's space.
//   This WORKS as long as the parent doesn't clip its children (most don't by default).
//   We also reserve outer padding so nothing clips our shadows.
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Applies the neumorphic raised-surface effect.
 * Must be used with a padding wrapper to give shadow room.
 * The AppCard composable handles this automatically.
 */
fun Modifier.neumorphicSurface(
    radius: Dp = Radius.xl,
    pressed: Boolean = false,
    shadowIntensity: Float = 1f,
): Modifier = composed {
    val density = LocalDensity.current

    this
        .drawBehind {
            val radiusPx = radius.toPx()
            val offset   = with(density) { (10.dp * shadowIntensity).toPx() }
            val blur     = with(density) { (20.dp * shadowIntensity).toPx() }

            drawIntoCanvas { canvas ->
                if (!pressed) {
                    // ── White highlight: shifted UP-LEFT ──────────────────────
                    canvas.drawRoundRect(
                        left    = -offset,
                        top     = -offset,
                        right   = size.width  - offset,
                        bottom  = size.height - offset,
                        radiusX = radiusPx,
                        radiusY = radiusPx,
                        paint   = neumorphPaint(NeumorphicColors.ShadowLight, blur)
                    )
                    // ── Dark depth: shifted DOWN-RIGHT ────────────────────────
                    canvas.drawRoundRect(
                        left    = offset,
                        top     = offset,
                        right   = size.width  + offset,
                        bottom  = size.height + offset,
                        radiusX = radiusPx,
                        radiusY = radiusPx,
                        paint   = neumorphPaint(NeumorphicColors.ShadowDark, blur)
                    )
                } else {
                    // Pressed: inner shadow (concave/recessed)
                    canvas.drawRoundRect(
                        left    = 0f, top    = 0f,
                        right   = size.width, bottom = size.height,
                        radiusX = radiusPx, radiusY = radiusPx,
                        paint   = neumorphPaint(NeumorphicColors.ShadowDark.copy(alpha = 0.5f), blur / 2f,
                            blurStyle = BlurMaskFilter.Blur.INNER)
                    )
                }
            }
        }
        .clip(RoundedCornerShape(radius))
        .background(NeumorphicColors.Surface, RoundedCornerShape(radius))
}

private fun neumorphPaint(
    color: Color,
    blurRadius: Float,
    blurStyle: BlurMaskFilter.Blur = BlurMaskFilter.Blur.NORMAL
): Paint = Paint().apply {
    asFrameworkPaint().apply {
        isAntiAlias = true
        this.color = android.graphics.Color.TRANSPARENT
        setShadowLayer(blurRadius, 0f, 0f, color.toArgb())
        maskFilter = BlurMaskFilter(blurRadius, blurStyle)
        this.color = color.toArgb()
    }
}

/**
 * Inset (recessed) surface for progress tracks and text inputs.
 */
fun Modifier.neumorphicInset(radius: Dp = Radius.md): Modifier = composed {
    val density = LocalDensity.current
    this
        .clip(RoundedCornerShape(radius))
        .background(NeumorphicColors.SurfaceInset, RoundedCornerShape(radius))
        .drawBehind {
            val radiusPx = radius.toPx()
            val blur     = with(density) { 8.dp.toPx() }
            drawIntoCanvas { canvas ->
                canvas.drawRoundRect(
                    0f, 0f, size.width, size.height,
                    radiusPx, radiusPx,
                    neumorphPaint(NeumorphicColors.ShadowDark.copy(alpha = 0.5f), blur, BlurMaskFilter.Blur.INNER)
                )
            }
        }
}

/**
 * Legacy: cadenceSurface() — delegates to neumorphicSurface in light mode.
 */
@Composable
fun Modifier.cadenceSurface(
    cornerRadius: Dp = Radius.xl,
    elevation: Dp = 4.dp,
): Modifier {
    val isNeum = LocalIsNeumorphic.current
    val colors = LocalAppColors.current
    return if (isNeum) {
        this.neumorphicSurface(cornerRadius)
    } else {
        this
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.surface, RoundedCornerShape(cornerRadius))
    }
}
