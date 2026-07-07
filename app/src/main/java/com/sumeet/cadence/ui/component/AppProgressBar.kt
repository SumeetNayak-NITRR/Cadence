package com.sumeet.cadence.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sumeet.cadence.ui.theme.*

/**
 * Linear progress bar — themed for both modes.
 *
 * Track:
 *   Light: neumorphicInset() — recessed inset look
 *   Dark:  Surface3 background
 *
 * Fill:   Primary color, animates on composition (500ms easeOut)
 */
@Composable
fun AppProgressBar(
    progress: Float,   // 0f–1f
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    color: Color = LocalAppColors.current.primary
) {
    val animatedProgress by animateFloatAsState(
        targetValue   = progress.coerceIn(0f, 1f),
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label         = "progressBar"
    )
    val isNeum = LocalIsNeumorphic.current

    Box(
        modifier = modifier
            .height(height)
            .fillMaxWidth()
            .clip(RoundedCornerShape(height / 2))
            .then(
                if (isNeum) Modifier.neumorphicInset(height / 2)
                else Modifier.background(M3DarkColors.Surface3)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedProgress)
                .clip(RoundedCornerShape(height / 2))
                .background(color)
        )
    }
}
