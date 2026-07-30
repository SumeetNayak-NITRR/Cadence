package com.sumeet.cadence.ui.component

import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sumeet.cadence.ui.theme.*

/**
 * The primary card container — used on every screen.
 *
 * Light (Neumorphic):
 *   - 14dp outer padding so shadows can bleed out beyond the card edge
 *   - neumorphicSurface() draws white+grey shifted shadow rectangles outside the clip
 *   - No border — depth is purely shadow-based
 *
 * Dark (M3):
 *   - Surface1 background with subtle 0.5dp outline border
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = Radius.xl,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors  = LocalAppColors.current
    val isNeum  = LocalIsNeumorphic.current
    var pressed by remember { mutableStateOf(false) }
    val scale   by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) if (isNeum) 0.97f else 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "cardScale"
    )

    val cardModifier = modifier
        .scale(scale)
        .then(
            if (isNeum) {
                Modifier.neumorphicSurface(cornerRadius, pressed)
            } else {
                Modifier
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(colors.surface, RoundedCornerShape(cornerRadius))
                    .border(
                        width = 0.5f.dp,
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                androidx.compose.ui.graphics.Color(0xFF3A3A3C), // top highlight
                                androidx.compose.ui.graphics.Color(0xFF1C1C1E)  // bottom fade
                            )
                        ),
                        shape = RoundedCornerShape(cornerRadius)
                    )
            }
        )
        .let { m ->
            if (onClick != null) {
                m.pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            pressed = true
                            tryAwaitRelease()
                            pressed = false
                        },
                        onTap = { onClick() }
                    )
                }
            } else m
        }
        .padding(Spacing.lg)

    Column(modifier = cardModifier, content = content)
}
