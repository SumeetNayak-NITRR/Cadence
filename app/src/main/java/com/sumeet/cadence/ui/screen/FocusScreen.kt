package com.sumeet.cadence.ui.screen

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.sumeet.cadence.data.FocusState
import com.sumeet.cadence.ui.component.CircularProgressRing
import com.sumeet.cadence.ui.component.EyebrowSection
import com.sumeet.cadence.ui.theme.*

enum class PomoTab { FOCUS, SHORT_BREAK, LONG_BREAK }

@Composable
fun FocusScreen(
    navController: NavController,
    viewModel: com.sumeet.cadence.ui.viewmodel.HomeViewModel = hiltViewModel()
) {
    val colors    = LocalAppColors.current
    val typo      = LocalAppTypography.current
    val isNeum    = LocalIsNeumorphic.current

    val isRunning by FocusState.isFocusing.collectAsStateWithLifecycle()
    val timeLeft  by FocusState.pomoTimeLeft.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(PomoTab.FOCUS) }

    // Tab durations in seconds
    val totalSeconds = when (activeTab) {
        PomoTab.FOCUS       -> 25 * 60
        PomoTab.SHORT_BREAK -> 5 * 60
        PomoTab.LONG_BREAK  -> 15 * 60
    }

    val progress = (timeLeft.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val minutes  = timeLeft / 60
    val seconds  = timeLeft % 60

    // Subtle scale pulse on every tick when running
    val pulseAnim = rememberInfiniteTransition(label = "pulse")
    val pulseScale by pulseAnim.animateFloat(
        initialValue    = 1f,
        targetValue     = if (isRunning) 1.018f else 1f,
        animationSpec   = infiniteRepeatable(
            animation   = tween(1000, easing = FastOutSlowInEasing),
            repeatMode  = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Column(
        modifier              = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = Spacing.screen),
        horizontalAlignment   = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(52.dp))

        // Header
        Text(
            text  = "Focus Timer",
            style = typo.headingLarge.copy(color = colors.textPrimary)
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text  = "Stay locked in. Distractions off.",
            style = typo.bodyMedium.copy(color = colors.textSecondary)
        )

        Spacer(Modifier.height(Spacing.xxxl))

        // ── Hero Ring ─────────────────────────────────────────────────────────
        Box(
            modifier         = Modifier
                .size(280.dp)
                .then(
                    if (isNeum) Modifier.neumorphicSurface(Radius.full)
                    else Modifier
                        .clip(CircleShape)
                        .background(colors.surface)
                ),
            contentAlignment = Alignment.Center
        ) {
            // Glow behind ring in dark mode
            if (!isNeum) {
                Box(
                    modifier = Modifier
                        .size(260.dp)
                        .clip(CircleShape)
                        .background(
                            colors.primary.copy(alpha = 0.06f)
                        )
                )
            }

            CircularProgressRing(
                progress    = progress,
                size        = 240.dp,
                strokeWidth = 14.dp,
                color       = when (activeTab) {
                    PomoTab.FOCUS       -> colors.primary
                    PomoTab.SHORT_BREAK -> colors.success
                    PomoTab.LONG_BREAK  -> colors.catSkill
                }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier            = Modifier.scale(pulseScale)
                ) {
                    Text(
                        text  = String.format("%02d:%02d", minutes, seconds),
                        style = typo.displayLarge.copy(color = colors.textPrimary),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text  = when (activeTab) {
                            PomoTab.FOCUS       -> "focus"
                            PomoTab.SHORT_BREAK -> "short break"
                            PomoTab.LONG_BREAK  -> "long break"
                        },
                        style = typo.caption.copy(color = colors.textSecondary)
                    )
                }
            }
        }

        Spacer(Modifier.height(Spacing.xxxl))

        // ── Tab Selector ──────────────────────────────────────────────────────
        Row(
            modifier              = Modifier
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
                        .background(if (isActive) colors.primary else Color.Transparent)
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

        Spacer(Modifier.height(Spacing.xxxl))

        // ── Action Buttons ────────────────────────────────────────────────────
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment     = Alignment.CenterVertically
        ) {
            // Reset
            IconButton(
                onClick  = { viewModel.resetPomodoro() },
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = colors.textSecondary)
            }

            // Start / Pause
            Button(
                onClick   = {
                    if (isRunning) viewModel.pausePomodoro() else viewModel.startPomodoro()
                },
                modifier  = Modifier
                    .weight(1f)
                    .height(52.dp),
                colors    = ButtonDefaults.buttonColors(containerColor = colors.primary),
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
        }

        Spacer(Modifier.height(Spacing.xl))

        // ── Session info ──────────────────────────────────────────────────────
        Text(
            text  = "The RoutineMonitorService keeps the timer\nrunning even when you navigate away.",
            style = typo.caption.copy(color = colors.textMuted, textAlign = TextAlign.Center),
            textAlign = TextAlign.Center
        )
    }
}
