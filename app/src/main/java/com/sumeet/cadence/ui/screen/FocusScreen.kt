package com.sumeet.cadence.ui.screen

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.sumeet.cadence.data.FocusState
import com.sumeet.cadence.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

enum class PomoTab { FOCUS, SHORT_BREAK, LONG_BREAK }

private val focusQuotes = listOf(
    "Deep work is the superpower of the 21st century.",
    "One hour of focused work beats eight hours of distraction.",
    "Your future self is watching. Make it count.",
    "Discipline is choosing between what you want now and what you want most.",
    "The secret of getting ahead is getting started.",
    "Small consistent actions compound into extraordinary results.",
    "Protect your focus like it's your most valuable asset — because it is.",
    "Excellence is not a destination, it's a continuous journey.",
    "Do not wait. The time will never be just right.",
    "Energy flows where attention goes.",
    "Every minute of deep work is an investment in your future.",
    "Turn off the noise. Turn on the focus.",
    "The quality of your work depends on your undivided attention.",
    "Progress, not perfection.",
    "Hard things become easy with repetition.",
    "Be here. Be present. Do the work.",
    "Distraction is the enemy of depth.",
    "Great things are done by a series of small things brought together.",
    "You don't rise to the level of your goals; you fall to the level of your systems.",
    "Win the morning, win the day."
)

@Composable
fun FocusScreen(
    navController: NavController,
    viewModel: com.sumeet.cadence.ui.viewmodel.HomeViewModel = hiltViewModel()
) {
    val colors    = LocalAppColors.current
    val typo      = LocalAppTypography.current

    val isRunning by FocusState.isFocusing.collectAsStateWithLifecycle()
    val timeLeft  by FocusState.pomoTimeLeft.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(PomoTab.FOCUS) }
    // Track completed sessions this screen session (resets on recomposition, that's fine)
    var completedSessions by remember { mutableIntStateOf(0) }

    val totalSeconds = when (activeTab) {
        PomoTab.FOCUS       -> 25 * 60
        PomoTab.SHORT_BREAK -> 5 * 60
        PomoTab.LONG_BREAK  -> 15 * 60
    }

    val progress = (timeLeft.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val minutes  = timeLeft / 60
    val seconds  = timeLeft % 60

    // Detect session completion (timeLeft hits 0 while running)
    LaunchedEffect(timeLeft, isRunning) {
        if (timeLeft == 0 && activeTab == PomoTab.FOCUS) {
            completedSessions = (completedSessions + 1).coerceAtMost(4)
        }
    }

    val tabColor = when (activeTab) {
        PomoTab.FOCUS       -> colors.primary
        PomoTab.SHORT_BREAK -> colors.success
        PomoTab.LONG_BREAK  -> colors.catSkill
    }
    val tabLabel = when (activeTab) {
        PomoTab.FOCUS       -> "focus"
        PomoTab.SHORT_BREAK -> "short break"
        PomoTab.LONG_BREAK  -> "long break"
    }

    // Rotating focus quote
    var quoteIndex by remember { mutableIntStateOf((0 until focusQuotes.size).random()) }
    var quoteVisible by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(10_000)
            quoteVisible = false
            kotlinx.coroutines.delay(400)
            quoteIndex = (quoteIndex + 1) % focusQuotes.size
            quoteVisible = true
        }
    }

    // Animated tab glow color
    val glowColor by androidx.compose.animation.animateColorAsState(
        targetValue = tabColor.copy(alpha = if (colors.isDark) 0.12f else 0.06f),
        animationSpec = tween(600),
        label = "focusGlow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .background(
                Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = Offset(0.5f, 0.3f), // top-center
                    radius = 1200f
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen)
                .padding(bottom = 120.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(56.dp))


            // Header
            Text(
                text  = "Focus Timer",
                style = typo.headingLarge.copy(color = colors.textPrimary)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text  = "Deep work. No distractions.",
                style = typo.bodyMedium.copy(color = colors.textSecondary)
            )

            Spacer(Modifier.height(Spacing.xxl))

            // ── The Grand HUD Timer ──────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                GrandHudTimer(
                    progress  = progress,
                    timeText  = String.format("%02d:%02d", minutes, seconds),
                    label     = tabLabel,
                    color     = tabColor,
                    isRunning = isRunning,
                    completedSessions = completedSessions,
                    size      = 300.dp
                )

                // ── Full-screen button — top-right corner of the timer ────────
                val context = androidx.compose.ui.platform.LocalContext.current
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.surface.copy(alpha = 0.7f))
                        .clickable { 
                            val intent = android.content.Intent(context, com.sumeet.cadence.ui.screen.FlipClockActivity::class.java)
                            context.startActivity(intent)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = "Full Screen Clock",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // ── Tab Selector ─────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.full))
                    .background(colors.surface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PomoTab.values().forEach { tab ->
                    val isActive = tab == activeTab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radius.full))
                            .background(if (isActive) tabColor else Color.Transparent)
                            .clickable {
                                activeTab = tab
                                FocusState.setFocusing(false)
                                FocusState.setTimeLeft(
                                    when (tab) {
                                        PomoTab.FOCUS       -> 25 * 60
                                        PomoTab.SHORT_BREAK -> 5 * 60
                                        PomoTab.LONG_BREAK  -> 15 * 60
                                    }
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text  = when (tab) {
                                PomoTab.FOCUS       -> "Focus"
                                PomoTab.SHORT_BREAK -> "Short Break"
                                PomoTab.LONG_BREAK  -> "Long Break"
                            },
                            style = typo.labelLarge.copy(
                                color      = if (isActive) colors.onPrimary else colors.textSecondary,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(Spacing.xl))

            // ── Action Buttons ────────────────────────────────────────────────
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                // Start / Pause
                Button(
                    onClick   = {
                        if (isRunning) viewModel.pausePomodoro() else viewModel.startPomodoro()
                    },
                    modifier  = Modifier
                        .weight(1f)
                        .height(56.dp),
                    colors    = ButtonDefaults.buttonColors(containerColor = tabColor),
                    shape     = RoundedCornerShape(Radius.lg)
                ) {
                    Icon(
                        imageVector  = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint         = colors.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text  = if (isRunning) "Pause" else "Start Focus",
                        style = typo.labelLarge.copy(color = colors.onPrimary, fontWeight = FontWeight.Bold)
                    )
                }

                // Reset
                IconButton(
                    onClick  = { viewModel.resetPomodoro() },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = colors.textSecondary)
                }
            }

            Spacer(Modifier.height(Spacing.xxl))

            // ── Rotating Focus Quote ──────────────────────────────────────────
            androidx.compose.animation.AnimatedVisibility(
                visible = quoteVisible,
                enter = androidx.compose.animation.fadeIn(
                    animationSpec = androidx.compose.animation.core.tween(500)
                ),
                exit = androidx.compose.animation.fadeOut(
                    animationSpec = androidx.compose.animation.core.tween(300)
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.lg))
                        .background(colors.surface)
                        .padding(Spacing.lg),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "\"${focusQuotes[quoteIndex]}\"",
                            style = typo.bodyMedium.copy(
                                color = colors.textSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
// Grand HUD Timer — The showpiece multi-ring animated Canvas timer
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun GrandHudTimer(
    progress: Float,
    timeText: String,
    label: String,
    color: Color,
    isRunning: Boolean,
    completedSessions: Int = 0,
    modifier: Modifier = Modifier,
    size: Dp = 300.dp
) {
    val inf = rememberInfiniteTransition(label = "hud")

    // Ring 1: Outer sparse dashes — slow counter-clockwise
    val rotOuter by inf.animateFloat(
        initialValue = 0f, targetValue = -360f,
        animationSpec = infiniteRepeatable(tween(25000, easing = LinearEasing), RepeatMode.Restart),
        label = "rotOuter"
    )
    // Ring 2: Middle dense dots — medium clockwise
    val rotMid by inf.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Restart),
        label = "rotMid"
    )
    // Ring 3: Inner tick marks — fast clockwise
    val rotInner by inf.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "rotInner"
    )

    // Breathing / pulse when running
    val breathe by inf.animateFloat(
        initialValue = 0.0f, targetValue = if (isRunning) 1.0f else 0.0f,
        animationSpec = infiniteRepeatable(
            tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse
        ),
        label = "breathe"
    )

    // Orb dot spinning around the progress arc when running
    val orbAngle by inf.animateFloat(
        initialValue = -90f, targetValue = -90f + 360f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "orb"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.toPx() / 2
            val cy = size.toPx() / 2
            val maxR = size.toPx() / 2

            // ── Layer 0: Ambient glow disk when running ────────────────────
            if (isRunning) {
                val glowRadius = maxR * 0.70f + breathe * 8f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = 0.12f * breathe), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(cx, cy)
                )
            }

            // ── Layer 1: Outermost sparse dashes ring ──────────────────────
            val outerR = maxR * 0.95f
            rotate(rotOuter, pivot = Offset(cx, cy)) {
                drawArc(
                    color = color.copy(alpha = 0.22f),
                    startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    style = Stroke(
                        width = 2.5f.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 22f))
                    ),
                    topLeft = Offset(cx - outerR, cy - outerR),
                    size = Size(outerR * 2, outerR * 2)
                )
            }

            // ── Layer 2: Middle dense dot ring ─────────────────────────────
            val midR = maxR * 0.82f
            rotate(rotMid, pivot = Offset(cx, cy)) {
                drawArc(
                    color = color.copy(alpha = 0.35f),
                    startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 10f))
                    ),
                    topLeft = Offset(cx - midR, cy - midR),
                    size = Size(midR * 2, midR * 2)
                )
            }

            // ── Layer 3: Inner tick mark ring ──────────────────────────────
            val tickR = maxR * 0.68f
            rotate(rotInner, pivot = Offset(cx, cy)) {
                drawArc(
                    color = color.copy(alpha = 0.18f),
                    startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    style = Stroke(
                        width = 1.5f.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 14f))
                    ),
                    topLeft = Offset(cx - tickR, cy - tickR),
                    size = Size(tickR * 2, tickR * 2)
                )
            }

            // ── Layer 4: Progress track (background arc) ───────────────────
            val trackR = maxR * 0.56f
            drawArc(
                color = color.copy(alpha = 0.10f),
                startAngle = -90f, sweepAngle = 360f, useCenter = false,
                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round),
                topLeft = Offset(cx - trackR, cy - trackR),
                size = Size(trackR * 2, trackR * 2)
            )

            // ── Layer 4b: Glow halo behind progress arc ────────────────────
            if (isRunning && progress > 0.01f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            color.copy(alpha = 0.25f * breathe),
                            color.copy(alpha = 0.35f * breathe)
                        ),
                        center = Offset(cx, cy)
                    ),
                    startAngle = -90f, sweepAngle = 360f * progress, useCenter = false,
                    style = Stroke(width = 28.dp.toPx(), cap = StrokeCap.Round),
                    topLeft = Offset(cx - trackR, cy - trackR),
                    size = Size(trackR * 2, trackR * 2)
                )
            }

            // ── Layer 5: Main progress arc ─────────────────────────────────
            if (progress > 0.01f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            color.copy(alpha = 0.6f),
                            color,
                            color
                        ),
                        center = Offset(cx, cy)
                    ),
                    startAngle = -90f, sweepAngle = 360f * progress, useCenter = false,
                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round),
                    topLeft = Offset(cx - trackR, cy - trackR),
                    size = Size(trackR * 2, trackR * 2)
                )
            }

            // ── Layer 6: Orbiting dot at the tip of the arc ────────────────
            if (isRunning && progress > 0.01f) {
                val arcTipAngle = (-90f + 360f * progress) * (Math.PI / 180f).toFloat()
                val dotX = cx + trackR * cos(arcTipAngle)
                val dotY = cy + trackR * sin(arcTipAngle)
                // Outer glow
                drawCircle(
                    color = color.copy(alpha = 0.4f * breathe),
                    radius = 10.dp.toPx(),
                    center = Offset(dotX, dotY)
                )
                // Inner solid dot
                drawCircle(
                    color = Color.White,
                    radius = 5.dp.toPx(),
                    center = Offset(dotX, dotY)
                )
            }
        }

        // ── Center text ───────────────────────────────────────────────────────
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Dot indicators (session count) — filled dots = completed sessions
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { i ->
                    val isFilled = i < completedSessions
                    Box(
                        modifier = Modifier
                            .size(if (isFilled) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isFilled) color
                                else color.copy(alpha = 0.25f)
                            )
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text  = timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight    = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color         = LocalAppColors.current.textPrimary
                ),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text  = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 6.sp,
                    color         = color,
                    fontWeight    = FontWeight.SemiBold
                )
            )
        }
    }
}
