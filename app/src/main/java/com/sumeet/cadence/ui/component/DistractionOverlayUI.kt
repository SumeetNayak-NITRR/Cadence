package com.sumeet.cadence.ui.component

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumeet.cadence.ui.theme.LocalAppColors
import com.sumeet.cadence.ui.theme.LocalAppTypography
import com.sumeet.cadence.ui.theme.Radius
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import com.google.accompanist.drawablepainter.rememberDrawablePainter

@Composable
fun DistractionOverlayUI(
    blockLabel: String,
    appName: String,
    appIcon: Drawable?,
    onDismiss: () -> Unit,
    onSnooze: (Int) -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    // Two-stage flow: friction screen → intentionality screen
    var showIntentionalityScreen by remember { mutableStateOf(false) }

    // Subtle background dim that consumes touches
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { /* Consume */ },
                    onTap = { /* Consume */ }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Floating Card
        Box(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surface)
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            if (showIntentionalityScreen) {
                IntentionalityScreen(
                    appName = appName,
                    appIcon = appIcon,
                    colors = colors,
                    typo = typo,
                    onSnooze = onSnooze,
                    onDismiss = onDismiss
                )
            } else {
                FrictionScreen(
                    blockLabel = blockLabel,
                    appName = appName,
                    appIcon = appIcon,
                    colors = colors,
                    typo = typo,
                    onDismiss = onDismiss,
                    onNeedIt = { showIntentionalityScreen = true }
                )
            }
        }
    }
}

@Composable
private fun FrictionScreen(
    blockLabel: String,
    appName: String,
    appIcon: Drawable?,
    colors: com.sumeet.cadence.ui.theme.AppColors,
    typo: com.sumeet.cadence.ui.theme.AppTypography,
    onDismiss: () -> Unit,
    onNeedIt: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "breathe")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breatheScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // App Icon with breathing pulse
        Box(
            modifier = Modifier
                .size(96.dp)
                .scale(scale)
                .background(colors.primary.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (appIcon != null) {
                Image(
                    painter = rememberDrawablePainter(appIcon),
                    contentDescription = appName,
                    modifier = Modifier.size(60.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(colors.primary.copy(alpha = 0.6f), CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Eyebrow label
        Text(
            text = "YOU'RE IN FOCUS",
            style = typo.eyebrow.copy(
                color = colors.primary,
                fontSize = 11.sp,
                letterSpacing = 6.sp
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Block name
        Text(
            text = blockLabel,
            style = typo.headingLarge.copy(
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Is $appName essential right now?",
            style = typo.bodyMedium.copy(color = colors.textSecondary),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(36.dp))

        // Primary: I need it (leads to intentionality)
        Button(
            onClick = onNeedIt,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
            shape = CircleShape
        ) {
            Text(
                text = "I need it — set a timer",
                style = typo.labelLarge.copy(color = colors.onPrimary, fontWeight = FontWeight.SemiBold)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Secondary: Just dismiss — user is aware, no forced action
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Close $appName",
                style = typo.labelMedium.copy(color = colors.textMuted)
            )
        }
    }
}

@Composable
private fun IntentionalityScreen(
    appName: String,
    appIcon: Drawable?,
    colors: com.sumeet.cadence.ui.theme.AppColors,
    typo: com.sumeet.cadence.ui.theme.AppTypography,
    onSnooze: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "HOW MUCH TIME?",
            style = typo.eyebrow.copy(
                color = colors.primary,
                fontSize = 11.sp,
                letterSpacing = 6.sp
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (appIcon != null) {
            Image(
                painter = rememberDrawablePainter(appIcon),
                contentDescription = appName,
                modifier = Modifier.size(52.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Text(
            text = "How much time do you actually need in $appName?",
            style = typo.bodyMedium.copy(color = colors.textPrimary),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Timer options
        listOf(
            1 to "⚡ Quick Check (1 min)",
            5 to "💬 Short Reply (5 min)",
            15 to "☕ Break (15 min)"
        ).forEach { (minutes, label) ->
            OutlinedButton(
                onClick = { onSnooze(minutes) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(Radius.lg),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline)
            ) {
                Text(
                    text = label,
                    style = typo.labelMedium.copy(color = colors.textPrimary)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(onClick = onDismiss) {
            Text(
                text = "Close $appName",
                style = typo.labelMedium.copy(color = colors.textMuted)
            )
        }
    }
}

@Composable
fun HardBlockOverlayUI(
    appName: String,
    appIcon: Drawable?,
    isStrict: Boolean = false,
    onCloseApp: () -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    // Subtle background dim that consumes touches
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { /* Consume */ },
                    onTap = { /* Consume */ }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Floating Card
        Box(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surface)
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // App Icon
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .background(colors.danger.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (appIcon != null) {
                        Image(
                            painter = rememberDrawablePainter(appIcon),
                            contentDescription = appName,
                            modifier = Modifier.size(60.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(colors.danger.copy(alpha = 0.6f), CircleShape)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Eyebrow label
                Text(
                    text = if (isStrict) "STRICT MODE" else "TIME'S UP",
                    style = typo.eyebrow.copy(
                        color = colors.danger,
                        fontSize = 11.sp,
                        letterSpacing = 6.sp
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Heading
                Text(
                    text = "No more time for $appName",
                    style = typo.headingLarge.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (isStrict) "Strict Mode is enabled. Snoozing is disabled during this focus session. Back to work!" 
                           else "You've used all your allotted snooze time for this focus session. Back to work!",
                    style = typo.bodyMedium.copy(color = colors.textSecondary),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(36.dp))

                // Primary Action: Close App
                Button(
                    onClick = onCloseApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                    shape = CircleShape
                ) {
                    Text(
                        text = "Close $appName",
                        style = typo.labelLarge.copy(color = colors.onPrimary, fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

