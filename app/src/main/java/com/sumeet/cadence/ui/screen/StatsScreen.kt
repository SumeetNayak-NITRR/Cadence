package com.sumeet.cadence.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.sumeet.cadence.ui.component.*
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.viewmodel.AppUsageUiModel
import com.sumeet.cadence.ui.viewmodel.StatsUiState
import com.sumeet.cadence.ui.viewmodel.StatsViewModel

@Composable
fun StatsScreen(
    navController: NavController,
    viewModel: StatsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Focus", "Tasks", "Routine")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Spacer(Modifier.height(52.dp))

        // Screen Header
        Text(
            text = "Statistics",
            style = typo.headingLarge.copy(color = colors.textPrimary),
            modifier = Modifier.padding(horizontal = Spacing.screen)
        )
        
        Spacer(Modifier.height(Spacing.md))

        // Custom Tab Row with animated underline
        CustomTabRow(
            tabs = tabs,
            selectedTabIndex = selectedTab,
            onTabSelected = { selectedTab = it },
            modifier = Modifier.padding(horizontal = Spacing.screen)
        )

        Spacer(Modifier.height(Spacing.xl))

        // Content
        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedTab) {
                0 -> OverviewTabContent(uiState, viewModel, navController)
                1 -> FocusHistoryTab(uiState)
                2 -> TaskHistoryTab(uiState)
                3 -> RoutineInsightsTab(uiState)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Custom Tab Row
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun CustomTabRow(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    // We will distribute tabs equally or flow them. Let's do equal width for now.
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val tabWidth = maxWidth / tabs.size
        
        // Animated indicator position
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * selectedTabIndex,
            animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
            label = "tabIndicator"
        )
        
        Column {
            Row(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, title ->
                    val isSelected = index == selectedTabIndex
                    Box(
                        modifier = Modifier
                            .width(tabWidth)
                            .clickable { onTabSelected(index) }
                            .padding(vertical = Spacing.sm),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            style = typo.labelLarge.copy(
                                color = if (isSelected) colors.primary else colors.textMuted,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        )
                    }
                }
            }
            
            // Indicator Underline
            Box(
                modifier = Modifier
                    .width(tabWidth)
                    .offset(x = indicatorOffset)
                    .padding(horizontal = 16.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(Radius.full))
                    .background(colors.primary)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Tab Contents
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun OverviewTabContent(uiState: StatsUiState, viewModel: StatsViewModel, navController: NavController) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screen)
            .padding(bottom = 100.dp) // padding for bottom nav
    ) {
        // Period Picker Chip
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(Radius.full))
                .background(colors.surface)
                .clickable { /* TODO dropdown */ }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = uiState.period,
                style = typo.labelLarge.copy(color = colors.textPrimary)
            )
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = colors.textSecondary)
        }

        Spacer(Modifier.height(Spacing.xl))

        // 2x2 Metric Grid
        val focusHours = uiState.focusTimeMin / 60
        val focusMins = uiState.focusTimeMin % 60
        
        Row(modifier = Modifier.fillMaxWidth()) {
            MetricCard(
                eyebrow = "FOCUS TIME",
                value = "${focusHours}h",
                unit = "${focusMins}m",
                trend = uiState.focusTimeTrend,
                trendPositive = uiState.focusTimeTrendPositive,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            MetricCard(
                eyebrow = "TASKS DONE",
                value = uiState.tasksDone.toString(),
                trend = uiState.tasksDoneTrend,
                trendPositive = uiState.tasksDoneTrendPositive,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            MetricCard(
                eyebrow = "BLOCKS DONE",
                value = uiState.blocksDone.toString(),
                trend = uiState.blocksDoneTrend,
                trendPositive = uiState.blocksDoneTrendPositive,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            MetricCard(
                eyebrow = "DISTRACTIONS",
                value = uiState.distractions.toString(),
                trend = uiState.distractionsTrend,
                trendPositive = uiState.distractionsTrendPositive,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(Spacing.xxl))

        // Focus Chart Card
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                "FOCUS TIME THIS WEEK",
                style = typo.eyebrow.copy(color = colors.textMuted, letterSpacing = 1.5.sp)
            )
            Spacer(Modifier.height(Spacing.lg))
            
            FocusLineChart(
                data = uiState.weeklyFocusChartData,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            )
        }

        Spacer(Modifier.height(Spacing.xl))

        // Focus Score Card
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("FOCUS SCORE", style = typo.eyebrow.copy(color = colors.textMuted, letterSpacing = 1.5.sp))
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = uiState.focusScore.toString(),
                            style = typo.displayLarge.copy(color = colors.textPrimary, letterSpacing = (-0.5).sp)
                        )
                        Text(
                            text = " /100",
                            style = typo.bodyMedium.copy(color = colors.textSecondary),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (uiState.focusScore >= 70) "Excellent consistency" else "Needs Improvement",
                        style = typo.caption.copy(color = colors.primary)
                    )
                }
                
                CircularProgressRing(
                    progress = uiState.focusScore / 100f,
                    size = 72.dp,
                    strokeWidth = 8.dp
                ) {
                    Text(
                        "${uiState.focusScore}%", 
                        style = typo.labelMedium.copy(color = colors.textPrimary)
                    )
                }
            }
        }

        Spacer(Modifier.height(Spacing.xl))

        // Digital Wellbeing - Top Used Apps
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("DIGITAL WELLBEING", style = typo.eyebrow.copy(color = colors.textMuted, letterSpacing = 1.5.sp))
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${uiState.totalScreenTimeMin / 60}h ${uiState.totalScreenTimeMin % 60}m total today",
                        style = typo.caption.copy(color = colors.primary, fontWeight = FontWeight.SemiBold)
                    )
                }
            }
            Spacer(Modifier.height(Spacing.lg))
            
            if (uiState.topUsedApps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No usage data. Grant Usage Access in Settings.",
                        style = typo.caption.copy(color = colors.textSecondary)
                    )
                }
            } else {
                uiState.topUsedApps.forEachIndexed { index, app ->
                    AppUsageRow(
                        app = app,
                        maxDurationMin = uiState.topUsedApps.maxOfOrNull { it.durationMin }?.coerceAtLeast(1) ?: 1
                    )
                    if (index < uiState.topUsedApps.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 4.dp),
                            color = colors.outline.copy(alpha = 0.15f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(Spacing.xl))

        // App Tracking
        AppCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { navController.navigate(Screen.AppWhitelist.route) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("APP TRACKING", style = typo.eyebrow.copy(color = colors.textMuted, letterSpacing = 1.5.sp))
                    Spacer(Modifier.height(4.dp))
                    Text("Manage Blocked & Allowed Apps", style = typo.bodyMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium))
                }
                Icon(Icons.Outlined.ChevronRight, contentDescription = "Go", tint = colors.textMuted)
            }
        }
    }
}

@Composable
private fun AppUsageRow(app: AppUsageUiModel, maxDurationMin: Int) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    val durationText = if (app.durationMin >= 60) {
        val hrs = app.durationMin / 60
        val mins = app.durationMin % 60
        if (mins > 0) "${hrs} hr, ${mins} mins" else "${hrs} hr"
    } else {
        "${app.durationMin} minutes"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // App Icon (real icon from PackageManager)
        val painter: Painter? = app.icon?.let { rememberDrawablePainter(it) }
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface),
            contentAlignment = Alignment.Center
        ) {
            if (painter != null) {
                Image(
                    painter = painter,
                    contentDescription = app.appName,
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                )
            } else {
                Text(
                    text = app.appName.take(1).uppercase(),
                    style = typo.headingMedium.copy(color = colors.primary, fontWeight = FontWeight.Bold)
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text(
                app.appName,
                style = typo.headingMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.Normal),
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                durationText,
                style = typo.bodyMedium.copy(color = colors.textSecondary)
            )
        }
        
        Spacer(Modifier.width(16.dp))
        
        // Vertical Divider
        Box(
            modifier = Modifier
                .height(40.dp)
                .width(1.dp)
                .background(colors.outline.copy(alpha = 0.3f))
        )
        
        Spacer(Modifier.width(16.dp))
        
        Icon(
            imageVector = Icons.Outlined.HourglassEmpty,
            contentDescription = "Block time",
            tint = colors.textSecondary,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
fun PlaceholderTabContent(message: String) {
    val typo = LocalAppTypography.current
    val colors = LocalAppColors.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, style = typo.bodyMedium.copy(color = colors.textSecondary))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Custom Canvas Line Chart
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun FocusLineChart(data: List<Float>, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    // Animate the path drawing
    var animationPlayed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animationPlayed = true }
    
    val fillFraction by animateFloatAsState(
        targetValue = if (animationPlayed) 1f else 0f,
        animationSpec = tween(1500, easing = FastOutSlowInEasing),
        label = "chartAnim"
    )

    val primaryColor = colors.primary
    val gradientColor = primaryColor.copy(alpha = 0.15f)
    
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize().padding(top = 16.dp, bottom = 24.dp)) {
            val maxData = (data.maxOrNull() ?: 0f).coerceAtLeast(4f) // Min height of 4 hours
            val width = size.width
            val height = size.height
            
            // X-axis spacing
            val xStep = width / (data.size - 1)
            
            // Draw horizontal grid lines (0h, max/2h, maxh)
            val gridColor = colors.outline.copy(alpha = 0.3f)
            drawLine(gridColor, Offset(0f, height), Offset(width, height), strokeWidth = 1f) // 0
            drawLine(gridColor, Offset(0f, height / 2), Offset(width, height / 2), strokeWidth = 1f) // Mid
            drawLine(gridColor, Offset(0f, 0f), Offset(width, 0f), strokeWidth = 1f) // Top
            
            val path = Path()
            val fillPath = Path()
            
            val points = mutableListOf<Offset>()
            
            data.forEachIndexed { index, value ->
                val x = index * xStep
                // Map value to Y coordinate (inverted since 0 is top)
                val y = height - ((value / maxData) * height)
                points.add(Offset(x, y))
            }
            
            if (points.isNotEmpty()) {
                path.moveTo(points.first().x, points.first().y)
                fillPath.moveTo(points.first().x, height)
                fillPath.lineTo(points.first().x, points.first().y)
                
                // Draw cubic bezier curves for smooth lines
                for (i in 0 until points.size - 1) {
                    val p1 = points[i]
                    val p2 = points[i + 1]
                    
                    val controlX = (p1.x + p2.x) / 2
                    
                    path.cubicTo(
                        x1 = controlX, y1 = p1.y,
                        x2 = controlX, y2 = p2.y,
                        x3 = p2.x, y3 = p2.y
                    )
                    
                    fillPath.cubicTo(
                        x1 = controlX, y1 = p1.y,
                        x2 = controlX, y2 = p2.y,
                        x3 = p2.x, y3 = p2.y
                    )
                }
                
                fillPath.lineTo(points.last().x, height)
                fillPath.close()
                
                // Draw Fill
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(gradientColor, Color.Transparent),
                        startY = 0f,
                        endY = height
                    )
                )
                
                // Draw Line (animated)
                // We use PathMeasure in raw Android Canvas to animate stroke, but for simplicity in Compose
                // we can just draw the path. In a real app we'd wrap PathMeasure for the drawing reveal.
                drawPath(
                    path = path,
                    color = primaryColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                
                // Draw final point circle
                val lastPoint = points.last()
                drawCircle(
                    color = primaryColor,
                    radius = 5.dp.toPx(),
                    center = lastPoint
                )
                drawCircle(
                    color = colors.surface,
                    radius = 2.dp.toPx(),
                    center = lastPoint
                )
            }
        }
        
        // Custom X Axis Labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { day ->
                Text(
                    text = day,
                    style = typo.caption.copy(color = colors.textMuted)
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Other Tabs Implementation
// -----------------------------------------------------------------------------

@Composable
fun FocusHistoryTab(uiState: StatsUiState) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screen)
            .padding(bottom = 100.dp)
    ) {
        Text("RECENT FOCUS SESSIONS", style = typo.eyebrow.copy(color = colors.textMuted))
        Spacer(Modifier.height(Spacing.md))
        
        if (uiState.recentFocusSessions.isEmpty()) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "No focus sessions recorded yet.",
                    style = typo.bodyMedium.copy(color = colors.textSecondary)
                )
            }
        } else {
            uiState.recentFocusSessions.forEach { session ->
                AppCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(session.category ?: "Focus", style = typo.bodyMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium))
                            Spacer(Modifier.height(2.dp))
                            Text(session.dateKey, style = typo.caption.copy(color = colors.textSecondary))
                        }
                        Text("${session.durationMin ?: 0} min", style = typo.headingMedium.copy(color = colors.primary))
                    }
                }
            }
        }
    }
}

@Composable
fun TaskHistoryTab(uiState: StatsUiState) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screen)
            .padding(bottom = 100.dp)
    ) {
        Text("TASKS COMPLETED (LAST 7 DAYS)", style = typo.eyebrow.copy(color = colors.textMuted))
        Spacer(Modifier.height(Spacing.md))
        
        AppCard(modifier = Modifier.fillMaxWidth()) {
            TaskBarChart(
                data = uiState.weeklyTasksCompletedData,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            )
        }
    }
}

@Composable
fun TaskBarChart(data: List<Float>, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    
    // Animate bar heights
    var animationPlayed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animationPlayed = true }
    
    val fillFraction by animateFloatAsState(
        targetValue = if (animationPlayed) 1f else 0f,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "barAnim"
    )

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize().padding(top = 16.dp, bottom = 32.dp)) {
            val maxData = (data.maxOrNull() ?: 0f).coerceAtLeast(5f)
            val width = size.width
            val height = size.height
            val barWidth = (width / data.size) * 0.5f
            val spacing = (width / data.size)
            
            val gridColor = colors.outline.copy(alpha = 0.3f)
            drawLine(gridColor, Offset(0f, height), Offset(width, height), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, height / 2), Offset(width, height / 2), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, 0f), Offset(width, 0f), strokeWidth = 1f)
            
            data.forEachIndexed { index, value ->
                val x = (index * spacing) + (spacing / 2) - (barWidth / 2)
                val targetBarHeight = (value / maxData) * height
                val barHeight = targetBarHeight * fillFraction
                val y = height - barHeight
                
                drawRoundRect(
                    color = colors.primary,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
                )
            }
        }
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { day ->
                Text(text = day, style = typo.caption.copy(color = colors.textMuted))
            }
        }
    }
}

@Composable
fun RoutineInsightsTab(uiState: StatsUiState) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screen)
            .padding(bottom = 100.dp)
    ) {
        Text("FOCUS DISTRIBUTION", style = typo.eyebrow.copy(color = colors.textMuted))
        Spacer(Modifier.height(Spacing.md))
        
        if (uiState.categoryDistribution.isEmpty()) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "No category data available.",
                    style = typo.bodyMedium.copy(color = colors.textSecondary)
                )
            }
        } else {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    uiState.categoryDistribution.forEach { (cat, pct) ->
                        val pctInt = (pct * 100).toInt()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(cat, style = typo.bodyMedium.copy(color = colors.textPrimary), modifier = Modifier.weight(0.3f))
                            Box(modifier = Modifier.weight(0.5f).height(8.dp).clip(RoundedCornerShape(50)).background(colors.surface)) {
                                Box(modifier = Modifier.fillMaxWidth(pct).height(8.dp).clip(RoundedCornerShape(50)).background(colors.primary))
                            }
                            Text("$pctInt%", style = typo.monoNumbers.copy(color = colors.textSecondary), modifier = Modifier.weight(0.2f), textAlign = TextAlign.End)
                        }
                    }
                }
            }
        }
    }
}
