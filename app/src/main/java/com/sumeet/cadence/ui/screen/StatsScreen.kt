package com.sumeet.cadence.ui.screen

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.viewmodel.HomeViewModel
import com.sumeet.cadence.ui.component.cadenceSurface

@Composable
fun StatsScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColBackground)
    ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 52.dp, bottom = 24.dp)
        ) {
            Text(
                text = "Your Progress",
                style = TextStyle(
                    fontFamily = InterFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            )
        }

        Spacer(Modifier.height(16.dp))

        // Streak Ring
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            StreakRing(
                streak = uiState.streak,
                modifier = Modifier.size(240.dp)
            )
        }

        Spacer(Modifier.height(48.dp))

        // Daily Summary Cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatCard(
                title = "Blocks",
                value = "${uiState.blocksDone}/${uiState.blocksTotal}",
                color = ColPrimaryAccent,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Tasks",
                value = "${uiState.tasksDone}/${uiState.tasksTotal}",
                color = ColSuccess,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun StreakRing(streak: Int, modifier: Modifier = Modifier) {
    // We can animate the ring filling up
    val targetProgress = if (streak > 0) 1f else 0f
    val progressAnim by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(1500, easing = FastOutSlowInEasing),
        label = "StreakRing"
    )

    val surfaceColor = ColSurface
    val warningColor = ColWarning

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 24.dp.toPx()
            val radius = (size.minDimension - strokeWidth) / 2
            
            // Background track
            drawCircle(
                color = surfaceColor,
                radius = radius,
                style = Stroke(width = strokeWidth)
            )

            // Foreground progress
            if (progressAnim > 0f) {
                drawArc(
                    color = warningColor, // Use warning (orange) for fire/streak
                    startAngle = -90f,
                    sweepAngle = 360f * progressAnim,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        // Center Text
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$streak",
                style = TextStyle(
                    fontFamily = InterFamily,
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            )
            Text(
                text = "Day Streak",
                style = TextStyle(
                    fontFamily = InterFamily,
                    fontSize = 16.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}

@Composable
fun StatCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .cadenceSurface(16.dp, 4.dp)
            .padding(20.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = TextStyle(
                fontFamily = InterFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                letterSpacing = 0.05.em
            )
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = value,
            style = TextStyle(
                fontFamily = InterFamily,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        )
    }
}
