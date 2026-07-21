package com.sumeet.cadence.ui.screen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sumeet.cadence.data.AppPreferences
import com.sumeet.cadence.data.FocusState
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.math.cos
import kotlin.math.sin

@AndroidEntryPoint
class FlipClockActivity : ComponentActivity() {

    @Inject lateinit var prefs: AppPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let { c ->
            c.hide(WindowInsetsCompat.Type.systemBars())
            c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        setContent {
            val pomoLengthSeconds = prefs.pomoLength.collectAsStateWithLifecycle().value.toInt() * 60
            PomodoroFocusScreen(
                totalSeconds = pomoLengthSeconds,
                onClose = { finish() },
                onStartBreak = {
                    FocusState.setFocusing(false)
                    FocusState.setTimeLeft(pomoLengthSeconds)
                    finish()
                },
                onStartPomo = { FocusState.setFocusing(true) },
                onPausePomo = { FocusState.setFocusing(false) },
                onResetPomo = {
                    FocusState.setFocusing(false)
                    FocusState.setTimeLeft(pomoLengthSeconds)
                }
            )
        }
    }

    override fun onStart()  { super.onStart();  FocusState.setFullscreenOpen(true)  }
    override fun onStop()   { super.onStop();   FocusState.setFullscreenOpen(false) }
}

@Composable
fun PomodoroFocusScreen(
    totalSeconds: Int,
    onClose: () -> Unit,
    onStartBreak: () -> Unit,
    onStartPomo: () -> Unit,
    onPausePomo: () -> Unit,
    onResetPomo: () -> Unit
) {
    val isRunning by FocusState.isFocusing.collectAsStateWithLifecycle()
    val timeLeft  by FocusState.pomoTimeLeft.collectAsStateWithLifecycle()

    val isComplete = timeLeft == 0
    val progress   = if (totalSeconds > 0) timeLeft.toFloat() / totalSeconds.toFloat() else 0f
    val minutes    = timeLeft / 60
    val seconds    = timeLeft % 60

    // ── Infinite animations (same as widget, scaled up) ─────────────────────
    val inf = rememberInfiniteTransition(label = "hud")

    val rotOuter by inf.animateFloat(
        initialValue = 0f, targetValue = -360f,
        animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing)),
        label = "rotOuter"
    )
    val rotMid by inf.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing)),
        label = "rotMid"
    )
    val breathe by inf.animateFloat(
        initialValue = 0.3f, targetValue = if (isRunning) 1f else 0.3f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe"
    )

    val primaryBlue = Color(0xFF4D7CFE)   // same blue as the widget's color (colors.primary)
    val completedGreen = Color(0xFF26D97F)
    val accent = if (isComplete) completedGreen else primaryBlue

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D1A))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* absorb */ },
        contentAlignment = Alignment.Center
    ) {

        // ── Giant HUD canvas — exact same layers as widget but huge ──────────
        val hudSize = 300.dp
        Box(
            modifier = Modifier.size(hudSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx   = size.width  / 2f
                val cy   = size.height / 2f
                val maxR = size.width  / 2f

                // 1. Ambient glow
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(0.22f * breathe), Color.Transparent),
                        center = Offset(cx, cy), radius = maxR * 0.90f
                    ),
                    radius = maxR * 0.90f, center = Offset(cx, cy)
                )

                // 2. Outer dashes ring
                rotate(rotOuter, pivot = Offset(cx, cy)) {
                    drawArc(
                        color = accent.copy(alpha = 0.25f),
                        startAngle = 0f, sweepAngle = 360f, useCenter = false,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 18f))
                        ),
                        topLeft = Offset(cx - maxR * 0.95f, cy - maxR * 0.95f),
                        size   = Size(maxR * 1.90f, maxR * 1.90f)
                    )
                }

                // 3. Middle dots ring
                rotate(rotMid, pivot = Offset(cx, cy)) {
                    drawArc(
                        color = accent.copy(alpha = 0.40f),
                        startAngle = 0f, sweepAngle = 360f, useCenter = false,
                        style = Stroke(
                            width = 1.5f.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 10f))
                        ),
                        topLeft = Offset(cx - maxR * 0.77f, cy - maxR * 0.77f),
                        size   = Size(maxR * 1.54f, maxR * 1.54f)
                    )
                }

                // 4. Progress track (dim)
                val trackR = maxR * 0.60f
                drawArc(
                    color = accent.copy(alpha = 0.12f),
                    startAngle = -90f, sweepAngle = 360f, useCenter = false,
                    style = Stroke(10.dp.toPx(), cap = StrokeCap.Round),
                    topLeft = Offset(cx - trackR, cy - trackR),
                    size   = Size(trackR * 2f, trackR * 2f)
                )

                // 5. Progress arc
                if (progress > 0.01f) {
                    drawArc(
                        color = accent,
                        startAngle = -90f, sweepAngle = 360f * progress, useCenter = false,
                        style = Stroke(10.dp.toPx(), cap = StrokeCap.Round),
                        topLeft = Offset(cx - trackR, cy - trackR),
                        size   = Size(trackR * 2f, trackR * 2f)
                    )

                    // Arc tip dot
                    val tipAngle = (-90f + 360f * progress) * (Math.PI.toFloat() / 180f)
                    drawCircle(
                        color  = Color.White,
                        radius = 5.dp.toPx(),
                        center = Offset(cx + trackR * cos(tipAngle), cy + trackR * sin(tipAngle))
                    )
                    // Glow around tip
                    drawCircle(
                        color  = accent.copy(alpha = 0.45f * breathe),
                        radius = 12.dp.toPx(),
                        center = Offset(cx + trackR * cos(tipAngle), cy + trackR * sin(tipAngle))
                    )
                }
            }

            // Center text
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isComplete) {
                    Text("✓", color = accent, fontSize = 64.sp, fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        text = String.format("%02d:%02d", minutes, seconds),
                        color = Color.White,
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "remaining",
                        color = Color(0xFF555780),
                        fontSize = 11.sp,
                        letterSpacing = 2.sp
                    )
                }
            }
        }

        // ── Status chip ───────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 72.dp)
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = 0.15f))
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Text(
                text = when {
                    isComplete -> "● SESSION COMPLETE"
                    isRunning  -> "● FOCUSING"
                    else       -> "❙❙ PAUSED"
                },
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )
        }

        // ── Controls ──────────────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isComplete) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleControlButton(
                        icon = Icons.Rounded.Replay, label = "Restart",
                        bg = Color(0xFF1A1A30), tint = Color(0xFF888AAA),
                        size = 60.dp, iconSize = 24.dp, onClick = onResetPomo
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent)
                            .clickable { onStartBreak() }
                            .padding(horizontal = 32.dp, vertical = 14.dp)
                    ) {
                        Text(
                            "Start Break",
                            color = Color(0xFF080B18),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    CircleControlButton(
                        icon = Icons.Rounded.Replay, label = "Close",
                        bg = Color(0xFF1A1A30), tint = Color(0xFF888AAA),
                        size = 60.dp, iconSize = 22.dp, onClick = onClose
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleControlButton(
                        icon = Icons.Rounded.Replay, label = "Reset",
                        bg = Color(0xFF141422), tint = Color(0xFF444466),
                        size = 56.dp, iconSize = 22.dp, onClick = onResetPomo
                    )
                    CircleControlButton(
                        icon = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        label = if (isRunning) "Pause" else "Start",
                        bg = accent, tint = Color.White,
                        size = 80.dp, iconSize = 36.dp,
                        onClick = { if (isRunning) onPausePomo() else onStartPomo() }
                    )
                    CircleControlButton(
                        icon = Icons.Rounded.Replay, label = "Back",
                        bg = Color(0xFF141422), tint = Color(0xFF444466),
                        size = 56.dp, iconSize = 22.dp, onClick = onClose
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "tap to return",
                color = Color(0xFF2D2D50),
                fontSize = 11.sp,
                letterSpacing = 1.5.sp
            )
        }
    }
}

@Composable
private fun CircleControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bg: Color,
    tint: Color,
    size: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(bg)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color(0xFF444466), fontSize = 10.sp, letterSpacing = 1.sp)
    }
}
