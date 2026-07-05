package com.sumeet.cadence.ui.component

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sumeet.cadence.ui.theme.LocalCadenceColors

@Composable
fun Modifier.cadenceSurface(
    cornerRadius: Dp = 16.dp,
    elevation: Dp = 8.dp,
    backgroundColor: Color? = null
): Modifier {
    val colors = LocalCadenceColors.current
    val bg = backgroundColor ?: colors.surface

    return if (colors.isDark) {
        // Material 3 Dark: Standard shadow and flat surface
        this.shadow(elevation, RoundedCornerShape(cornerRadius))
            .background(bg, RoundedCornerShape(cornerRadius))
    } else {
        // Neumorphism Light: Dual soft shadows
        val lightColor = colors.shadowTop
        val darkColor = colors.shadowBottom
        
        this.drawBehind {
            val blurRadius = elevation.toPx()
            val offset = (elevation / 2).toPx()
            
            // Background Paint for shadows
            val paint = Paint()
            val frameworkPaint = paint.asFrameworkPaint()
            frameworkPaint.color = Color.Transparent.toArgb()
            
            if (blurRadius > 0) {
                frameworkPaint.maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
            }
            
            drawIntoCanvas { canvas ->
                // Draw Light Shadow (Top Left)
                frameworkPaint.color = lightColor.toArgb()
                canvas.save()
                canvas.translate(-offset, -offset)
                canvas.drawRoundRect(
                    0f, 0f, size.width, size.height,
                    cornerRadius.toPx(), cornerRadius.toPx(),
                    paint
                )
                canvas.restore()
                
                // Draw Dark Shadow (Bottom Right)
                frameworkPaint.color = darkColor.toArgb()
                canvas.save()
                canvas.translate(offset, offset)
                canvas.drawRoundRect(
                    0f, 0f, size.width, size.height,
                    cornerRadius.toPx(), cornerRadius.toPx(),
                    paint
                )
                canvas.restore()
            }
        }.background(bg, RoundedCornerShape(cornerRadius))
    }
}
