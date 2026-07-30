package com.sumeet.cadence.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.sumeet.cadence.ui.component.*
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.viewmodel.AppUsageUiModel
import com.sumeet.cadence.ui.viewmodel.HeatmapDay
import com.sumeet.cadence.ui.viewmodel.StatsUiState
import com.sumeet.cadence.ui.viewmodel.StatsViewModel

// ─────────────────────────────────────────────────────────────────────────────
// Root Screen
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun StatsScreen(
    navController: NavController,
    viewModel: StatsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Focus", "Tasks", "Screen", "Attendance")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Spacer(Modifier.height(52.dp))

        // Header Row: Title + Period Picker
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screen),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Statistics",
                style = typo.headingLarge.copy(color = colors.textPrimary)
            )

            // Period Dropdown
            var isDropdownExpanded by remember { mutableStateOf(false) }
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.full))
                        .background(colors.surface)
                        .clickable { isDropdownExpanded = true }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.period,
                        style = typo.labelMedium.copy(color = colors.textPrimary)
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(
                    expanded = isDropdownExpanded,
                    onDismissRequest = { isDropdownExpanded = false }
                ) {
                    listOf("This Week", "This Month", "This Year").forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option, style = typo.bodyMedium) },
                            onClick = {
                                viewModel.setPeriod(option)
                                isDropdownExpanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(Spacing.md))

        CustomTabRow(
            tabs = tabs,
            selectedTabIndex = selectedTab,
            onTabSelected = { selectedTab = it },
            modifier = Modifier.padding(horizontal = Spacing.screen)
        )

        Spacer(Modifier.height(Spacing.xl))

        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedTab) {
                0 -> OverviewTabContent(uiState)
                1 -> FocusTabContent(uiState)
                2 -> TasksTabContent(uiState)
                3 -> ScreenTabContent(uiState, navController)
                4 -> AttendanceTabContent(uiState)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Tab Row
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

    androidx.compose.foundation.lazy.LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(tabs.size) { index ->
            val isSelected = index == selectedTabIndex
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) colors.primary else colors.surface,
                animationSpec = tween(200),
                label = "tabBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.onPrimary else colors.textSecondary,
                animationSpec = tween(200),
                label = "tabText"
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.full))
                    .background(bgColor)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { onTabSelected(index) }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tabs[index],
                    style = typo.labelMedium.copy(
                        color = textColor,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    )
                )
            }
        }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
// TAB 1: OVERVIEW — Hero score + 4 quick stats + heatmap only
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun OverviewTabContent(uiState: StatsUiState) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screen)
            .padding(bottom = 100.dp)
    ) {
        
        // ── Jarvis Insight ──
        val insightText = when {
            uiState.focusScore >= 80 -> "You're in the zone! With a focus score this high, you are crushing your goals."
            uiState.focusScore >= 50 -> "Consistent effort. Try blocking out one more deep work session today to boost your score."
            else -> "A slow start, but that's okay. Let's schedule a 25-minute Pomodoro session to build momentum."
        }
        
        DailyBriefCard(
            goalName = "Performance Insight",
            insight = insightText,
            isPositive = uiState.focusScore >= 50,
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(Modifier.height(Spacing.lg))

        // ── Hero Focus Score ──
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Big ring on the left
                CircularProgressRing(
                    progress = uiState.focusScore / 100f,
                    size = 100.dp,
                    strokeWidth = 9.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = uiState.focusScore.toString(),
                            style = typo.headingLarge.copy(
                                color = colors.textPrimary,
                                letterSpacing = (-1).sp
                            )
                        )
                        Text(
                            text = "/100",
                            style = typo.caption.copy(color = colors.textSecondary)
                        )
                    }
                }

                Spacer(Modifier.width(Spacing.xl))

                Column {
                    Text("FOCUS SCORE", style = typo.eyebrow.copy(color = colors.textMuted))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when {
                            uiState.focusScore >= 80 -> "🔥 Outstanding"
                            uiState.focusScore >= 60 -> "✅ Excellent"
                            uiState.focusScore >= 40 -> "📈 Good progress"
                            else -> "🌱 Just getting started"
                        },
                        style = typo.bodyLarge.copy(color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                    )
                    Spacer(Modifier.height(8.dp))
                    // Mini streak badges
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatBadge(label = "🔥 ${uiState.currentStreak}d", color = colors.primary)
                        StatBadge(label = "Best ${uiState.longestStreak}d", color = colors.surface)
                    }
                }
            }
        }

        Spacer(Modifier.height(Spacing.lg))

        // ── 4 quick-stat chips in a 2×2 grid ──
        val focusHours = uiState.focusTimeMin / 60
        val focusMins  = uiState.focusTimeMin % 60

        Row(modifier = Modifier.fillMaxWidth()) {
            QuickStatChip(
                label = "Focus Time",
                value = "${focusHours}h ${focusMins}m",
                icon = Icons.Outlined.Timer,
                trend = uiState.focusTimeTrend,
                trendPositive = uiState.focusTimeTrendPositive,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            QuickStatChip(
                label = "Tasks Done",
                value = uiState.tasksDone.toString(),
                icon = Icons.Outlined.CheckCircle,
                trend = uiState.tasksDoneTrend,
                trendPositive = uiState.tasksDoneTrendPositive,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            QuickStatChip(
                label = "Blocks Done",
                value = uiState.blocksDone.toString(),
                icon = Icons.Outlined.ViewModule,
                trend = uiState.blocksDoneTrend,
                trendPositive = uiState.blocksDoneTrendPositive,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            QuickStatChip(
                label = "Distractions",
                value = uiState.distractions.toString(),
                icon = Icons.Outlined.NotificationsOff,
                trend = uiState.distractionsTrend,
                trendPositive = uiState.distractionsTrendPositive,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(Spacing.xl))

        // ── Heatmap ──
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ACTIVITY", style = typo.eyebrow.copy(color = colors.textMuted))
                Text("last 120 days", style = typo.caption.copy(color = colors.textSecondary))
            }
            Spacer(Modifier.height(Spacing.md))
            ContributionHeatmap(uiState.heatmapData)
            Spacer(Modifier.height(Spacing.sm))
            // Legend
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Less", style = typo.caption.copy(color = colors.textMuted, fontSize = 10.sp))
                listOf(0, 1, 2, 3, 4).forEach { level ->
                    val c = when(level) {
                        0 -> colors.outline.copy(alpha = 0.3f)
                        1 -> colors.primary.copy(alpha = 0.25f)
                        2 -> colors.primary.copy(alpha = 0.5f)
                        3 -> colors.primary.copy(alpha = 0.75f)
                        else -> colors.primary
                    }
                    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(c))
                }
                Text("More", style = typo.caption.copy(color = colors.textMuted, fontSize = 10.sp))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// TAB 2: FOCUS — Chart + Streaks + Session log
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun FocusTabContent(uiState: StatsUiState) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screen)
            .padding(bottom = 100.dp)
    ) {
        // ── Focus Trend Chart ──
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Text("FOCUS TREND", style = typo.eyebrow.copy(color = colors.textMuted))
            Spacer(Modifier.height(4.dp))
            val totalH = uiState.focusTimeMin / 60
            val totalM = uiState.focusTimeMin % 60
            Text(
                text = "${totalH}h ${totalM}m total",
                style = typo.headingMedium.copy(color = colors.textPrimary)
            )
            Spacer(Modifier.height(Spacing.lg))
            FocusLineChart(
                data = uiState.focusChartData,
                labels = uiState.focusChartLabels,
                modifier = Modifier.fillMaxWidth().height(180.dp)
            )
        }

        Spacer(Modifier.height(Spacing.lg))

        // ── Streak cards side by side ──
        Row(modifier = Modifier.fillMaxWidth()) {
            StreakCard(
                label = "Current Streak",
                days = uiState.currentStreak,
                emoji = "🔥",
                isHighlighted = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            StreakCard(
                label = "Longest Streak",
                days = uiState.longestStreak,
                emoji = "🏆",
                isHighlighted = false,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(Spacing.lg))

        // ── Recent sessions ──
        Text("RECENT SESSIONS", style = typo.eyebrow.copy(color = colors.textMuted))
        Spacer(Modifier.height(Spacing.sm))

        if (uiState.recentFocusSessions.isEmpty()) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                    Text("No sessions yet. Start your first focus block!", style = typo.bodyMedium.copy(color = colors.textSecondary), textAlign = TextAlign.Center)
                }
            }
        } else {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    uiState.recentFocusSessions.take(15).forEachIndexed { index, session ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Category color dot
                                val dotColor = categoryColor(session.category, colors.primary)
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        session.category ?: "Focus",
                                        style = typo.bodyMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        session.dateKey,
                                        style = typo.caption.copy(color = colors.textSecondary)
                                    )
                                }
                            }
                            Text(
                                "${session.durationMin ?: 0} min",
                                style = typo.monoNumbers.copy(color = colors.primary, fontWeight = FontWeight.SemiBold)
                            )
                        }
                        if (index < uiState.recentFocusSessions.take(15).lastIndex) {
                            HorizontalDivider(color = colors.outline.copy(alpha = 0.1f))
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// TAB 3: TASKS — Bar chart + category distribution
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun TasksTabContent(uiState: StatsUiState) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screen)
            .padding(bottom = 100.dp)
    ) {
        // ── Tasks summary row ──
        Row(modifier = Modifier.fillMaxWidth()) {
            AppCard(modifier = Modifier.weight(1f)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("COMPLETED", style = typo.eyebrow.copy(color = colors.textMuted))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        uiState.tasksDone.toString(),
                        style = typo.displayLarge.copy(color = colors.primary, letterSpacing = (-1).sp)
                    )
                    Text("tasks", style = typo.caption.copy(color = colors.textSecondary))
                }
            }
            Spacer(Modifier.width(10.dp))
            AppCard(modifier = Modifier.weight(1f)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("TREND", style = typo.eyebrow.copy(color = colors.textMuted))
                    Spacer(Modifier.height(4.dp))
                    val trend = uiState.tasksDoneTrend
                    val positive = uiState.tasksDoneTrendPositive
                    Text(
                        text = trend ?: "—",
                        style = typo.headingMedium.copy(
                            color = if (trend == null) colors.textSecondary
                                    else if (positive) Color(0xFF4CAF50) else Color(0xFFEF5350)
                        )
                    )
                    Text(
                        text = if (trend == null) "no prev data" else if (positive) "vs last period" else "vs last period",
                        style = typo.caption.copy(color = colors.textSecondary)
                    )
                }
            }
        }

        Spacer(Modifier.height(Spacing.lg))

        // ── Bar Chart ──
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Text("WEEKLY BREAKDOWN", style = typo.eyebrow.copy(color = colors.textMuted))
            Spacer(Modifier.height(Spacing.md))
            TaskBarChart(
                data = uiState.weeklyTasksCompletedData,
                modifier = Modifier.fillMaxWidth().height(180.dp)
            )
        }

        Spacer(Modifier.height(Spacing.lg))

        // ── Focus category distribution ──
        Text("FOCUS BREAKDOWN", style = typo.eyebrow.copy(color = colors.textMuted))
        Spacer(Modifier.height(Spacing.sm))

        if (uiState.categoryDistribution.isEmpty()) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                    Text("No focus data yet.", style = typo.bodyMedium.copy(color = colors.textSecondary))
                }
            }
        } else {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Radar Chart
                    CategoryRadarChart(
                        data = uiState.categoryDistribution,
                        modifier = Modifier.fillMaxWidth().height(220.dp).padding(16.dp)
                    )
                    
                    uiState.categoryDistribution.entries
                        .sortedByDescending { it.value }
                        .forEach { (cat, pct) ->
                            val pctInt = (pct * 100).toInt()
                            val dotColor = categoryColor(cat, colors.primary)
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                                        Text(cat, style = typo.bodyMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium))
                                    }
                                    Text("$pctInt%", style = typo.monoNumbers.copy(color = colors.textSecondary, fontWeight = FontWeight.SemiBold))
                                }
                                Spacer(Modifier.height(6.dp))
                                // Animated progress bar
                                var played by remember { mutableStateOf(false) }
                                LaunchedEffect(Unit) { played = true }
                                val animPct by animateFloatAsState(
                                    targetValue = if (played) pct else 0f,
                                    animationSpec = tween(800, easing = FastOutSlowInEasing),
                                    label = "catBar"
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(Radius.full))
                                        .background(colors.outline.copy(alpha = 0.2f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animPct)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(Radius.full))
                                            .background(
                                                Brush.horizontalGradient(listOf(dotColor, dotColor.copy(alpha = 0.6f)))
                                            )
                                    )
                                }
                            }
                        }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// TAB 4: SCREEN — Digital Wellbeing + productivity insights
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun ScreenTabContent(uiState: StatsUiState, navController: NavController) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screen)
            .padding(bottom = 100.dp)
    ) {
        // ── Screen time hero ──
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("TODAY'S SCREEN TIME", style = typo.eyebrow.copy(color = colors.textMuted))
                    Spacer(Modifier.height(4.dp))
                    val sh = uiState.totalScreenTimeMin / 60
                    val sm = uiState.totalScreenTimeMin % 60
                    Text(
                        text = "${sh}h ${sm}m",
                        style = typo.displayLarge.copy(color = colors.textPrimary, letterSpacing = (-1).sp)
                    )
                }
                // Mini ring for screen vs focus
                val screenH = uiState.totalScreenTimeMin.coerceAtLeast(1)
                val focusH  = uiState.focusTimeMin
                val ratio = (focusH.toFloat() / screenH).coerceIn(0f, 1f)
                CircularProgressRing(
                    progress = ratio,
                    size = 72.dp,
                    strokeWidth = 7.dp
                ) {
                    Text(
                        "${(ratio * 100).toInt()}%",
                        style = typo.caption.copy(color = colors.textPrimary, fontWeight = FontWeight.Bold)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Focus vs Screen Time ratio",
                style = typo.caption.copy(color = colors.textSecondary)
            )
        }

        Spacer(Modifier.height(Spacing.lg))

        // ── Productivity Insights ──
        Text("PRODUCTIVITY INSIGHTS", style = typo.eyebrow.copy(color = colors.textMuted))
        Spacer(Modifier.height(Spacing.sm))

        Row(modifier = Modifier.fillMaxWidth()) {
            InsightCard(
                icon = Icons.Outlined.CalendarToday,
                label = "Best Day",
                value = uiState.mostProductiveDay,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            InsightCard(
                icon = Icons.Outlined.Schedule,
                label = "Best Time",
                value = uiState.mostProductiveTime,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(Spacing.lg))

        // ── Top Apps ──
        Text("TOP APPS", style = typo.eyebrow.copy(color = colors.textMuted))
        Spacer(Modifier.height(Spacing.sm))

        if (uiState.topUsedApps.isEmpty()) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Grant Usage Access in Settings to see app usage.",
                            style = typo.bodyMedium.copy(color = colors.textSecondary),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                val maxMin = uiState.topUsedApps.maxOfOrNull { it.durationMin }?.coerceAtLeast(1) ?: 1
                Column {
                    uiState.topUsedApps.forEachIndexed { index, app ->
                        AppUsageRow(app = app, maxDurationMin = maxMin)
                        if (index < uiState.topUsedApps.lastIndex) {
                            HorizontalDivider(color = colors.outline.copy(alpha = 0.1f))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(Spacing.lg))

        // ── App Tracking shortcut ──
        AppCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { navController.navigate(Screen.AppWhitelist.route) }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Block, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text("App Blocking", style = typo.bodyMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium))
                        Text("Manage blocked & allowed apps", style = typo.caption.copy(color = colors.textSecondary))
                    }
                }
                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = colors.textMuted)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Reusable small composables
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun StatBadge(label: String, color: Color) {
    val typo = LocalAppTypography.current
    val textColor = LocalAppColors.current.textPrimary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(Radius.full))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(label, style = typo.caption.copy(color = textColor, fontWeight = FontWeight.SemiBold))
    }
}

@Composable
fun QuickStatChip(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    trend: String?,
    trendPositive: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    AppCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(colors.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(label, style = typo.caption.copy(color = colors.textMuted))
                Text(value, style = typo.headingMedium.copy(color = colors.textPrimary))
                if (trend != null) {
                    Text(
                        text = trend,
                        style = typo.caption.copy(
                            color = if (trendPositive) Color(0xFF4CAF50) else Color(0xFFEF5350),
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun StreakCard(label: String, days: Int, emoji: String, isHighlighted: Boolean, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    AppCard(modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(emoji, fontSize = 28.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$days",
                style = typo.displayLarge.copy(
                    color = if (isHighlighted) colors.primary else colors.textPrimary,
                    letterSpacing = (-1).sp
                )
            )
            Text("days", style = typo.caption.copy(color = colors.textSecondary))
            Spacer(Modifier.height(2.dp))
            Text(label.uppercase(), style = typo.eyebrow.copy(color = colors.textMuted))
        }
    }
}

@Composable
fun InsightCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    AppCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(14.dp))
                Text(label.uppercase(), style = typo.eyebrow.copy(color = colors.textMuted))
            }
            Text(value, style = typo.bodyLarge.copy(color = colors.textPrimary, fontWeight = FontWeight.SemiBold))
        }
    }
}

private fun categoryColor(category: String?, fallback: Color): Color {
    return when (category?.lowercase()) {
        "work"      -> Color(0xFF5C9DEB)
        "study"     -> Color(0xFF9B7FE8)
        "reading"   -> Color(0xFF4CAF8A)
        "exercise"  -> Color(0xFFFF8C42)
        "deep work" -> Color(0xFFEF5350)
        else        -> fallback
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// AppUsageRow
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AppUsageRow(app: AppUsageUiModel, maxDurationMin: Int) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    val durationText = if (app.durationMin >= 60) {
        val hrs = app.durationMin / 60
        val mins = app.durationMin % 60
        if (mins > 0) "${hrs}h ${mins}m" else "${hrs}h"
    } else {
        "${app.durationMin} min"
    }

    val barFraction = app.durationMin.toFloat() / maxDurationMin.toFloat()

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val painter: Painter? = app.icon?.let { rememberDrawablePainter(it) }
        Box(
            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(colors.surface),
            contentAlignment = Alignment.Center
        ) {
            if (painter != null) {
                Image(
                    painter = painter,
                    contentDescription = app.appName,
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp))
                )
            } else {
                Text(
                    app.appName.take(1).uppercase(),
                    style = typo.bodyLarge.copy(color = colors.primary, fontWeight = FontWeight.Bold)
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(app.appName, style = typo.bodyMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium), maxLines = 1)
                Text(durationText, style = typo.monoNumbers.copy(color = colors.textSecondary))
            }
            Spacer(Modifier.height(5.dp))
            // Usage bar
            var played by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { played = true }
            val animBar by animateFloatAsState(
                targetValue = if (played) barFraction else 0f,
                animationSpec = tween(700, easing = FastOutSlowInEasing),
                label = "appBar"
            )
            
            val barColor = when {
                app.durationMin < 30 -> Color(0xFF4CAF50)
                app.durationMin < 60 -> Color(0xFFFFA000)
                else -> Color(0xFFE53935)
            }
            
            Box(
                modifier = Modifier.fillMaxWidth().height(6.dp)
                    .clip(RoundedCornerShape(Radius.full))
                    .background(colors.outline.copy(alpha = 0.2f))
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(animBar).height(6.dp)
                        .clip(RoundedCornerShape(Radius.full))
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(barColor, barColor.copy(alpha = 0.7f))
                            )
                        )
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Focus Line Chart
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun FocusLineChart(data: List<Float>, labels: List<String>, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    var animationPlayed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animationPlayed = true }

    val fillFraction by animateFloatAsState(
        targetValue = if (animationPlayed) 1f else 0f,
        animationSpec = tween(1500, easing = FastOutSlowInEasing),
        label = "chartAnim"
    )

    val primaryColor = colors.primary
    val gradientColor = primaryColor.copy(alpha = 0.15f)

    if (data.size < 2) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("Not enough data", style = typo.caption.copy(color = colors.textMuted))
        }
        return
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize().padding(top = 16.dp, bottom = 24.dp)) {
            val maxData = (data.maxOrNull() ?: 0f).coerceAtLeast(2f)
            val width = size.width
            val height = size.height
            val xStep = width / (data.size - 1)

            val gridColor = colors.outline.copy(alpha = 0.2f)
            drawLine(gridColor, Offset(0f, height), Offset(width, height), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, height / 2), Offset(width, height / 2), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, 0f), Offset(width, 0f), strokeWidth = 1f)

            val path = Path()
            val fillPath = Path()
            val points = mutableListOf<Offset>()

            data.forEachIndexed { index, value ->
                val x = index * xStep
                val y = height - ((value / maxData) * height)
                points.add(Offset(x, y))
            }

            path.moveTo(points.first().x, points.first().y)
            fillPath.moveTo(points.first().x, height)
            fillPath.lineTo(points.first().x, points.first().y)

            for (i in 0 until points.size - 1) {
                val p1 = points[i]
                val p2 = points[i + 1]
                val controlX = (p1.x + p2.x) / 2
                path.cubicTo(controlX, p1.y, controlX, p2.y, p2.x, p2.y)
                fillPath.cubicTo(controlX, p1.y, controlX, p2.y, p2.x, p2.y)
            }
            val pathMeasure = androidx.compose.ui.graphics.PathMeasure()
            pathMeasure.setPath(path, false)
            val animatedPath = Path()
            pathMeasure.getSegment(0f, pathMeasure.length * fillFraction, animatedPath, true)

            // The fill path needs to be built from the animated path
            val animFillPath = Path()
            animFillPath.addPath(animatedPath)
            if (fillFraction > 0f) {
                // Find the last point of the animated path by measuring again
                val currentLength = pathMeasure.length * fillFraction
                val pos = pathMeasure.getPosition(currentLength)
                animFillPath.lineTo(pos.x, height)
                animFillPath.lineTo(points.first().x, height)
                animFillPath.close()
                
                drawPath(
                    path = animFillPath,
                    brush = Brush.verticalGradient(listOf(gradientColor, Color.Transparent), startY = 0f, endY = height)
                )
            }
            
            drawPath(path = animatedPath, color = primaryColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

            if (fillFraction == 1f) {
                val last = points.last()
                drawCircle(color = primaryColor, radius = 5.dp.toPx(), center = last)
                drawCircle(color = colors.surface, radius = 2.5f.dp.toPx(), center = last)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEach { label ->
                Text(text = label, style = typo.caption.copy(color = colors.textMuted, fontSize = 10.sp))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Task Bar Chart
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun TaskBarChart(data: List<Float>, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    var animationPlayed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animationPlayed = true }

    val fillFraction by animateFloatAsState(
        targetValue = if (animationPlayed) 1f else 0f,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "barAnim"
    )

    if (data.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("No data", style = typo.caption.copy(color = colors.textMuted))
        }
        return
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize().padding(top = 16.dp, bottom = 32.dp)) {
            val maxData = (data.maxOrNull() ?: 0f).coerceAtLeast(3f)
            val width = size.width
            val height = size.height
            val barWidth = (width / data.size) * 0.45f
            val spacing = width / data.size

            val gridColor = colors.outline.copy(alpha = 0.2f)
            drawLine(gridColor, Offset(0f, height), Offset(width, height), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, height / 2), Offset(width, height / 2), strokeWidth = 1f)

            data.forEachIndexed { index, value ->
                val x = (index * spacing) + (spacing / 2) - (barWidth / 2)
                val barHeight = ((value / maxData) * height) * fillFraction
                val y = height - barHeight

                // Gradient bar
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(colors.primary, colors.primary.copy(alpha = 0.5f)),
                        startY = y,
                        endY = height
                    ),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx())
                )
                
                // Value Label
                if (fillFraction > 0.8f && value > 0) {
                    val text = value.toInt().toString()
                    val textPaint = android.graphics.Paint().apply {
                        color = android.graphics.Color.GRAY
                        textSize = 32f
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        text,
                        x + (barWidth / 2),
                        y - 12f,
                        textPaint
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { day ->
                Text(text = day, style = typo.caption.copy(color = colors.textMuted))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Contribution Heatmap
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun ContributionHeatmap(data: List<HeatmapDay>) {
    val colors = LocalAppColors.current

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        reverseLayout = true // show most recent weeks on the right
    ) {
        val weeks = data.chunked(7).reversed()
        items(weeks) { week ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                week.forEach { day ->
                    val color = when (day.level) {
                        0    -> colors.outline.copy(alpha = 0.25f)
                        1    -> colors.primary.copy(alpha = 0.25f)
                        2    -> colors.primary.copy(alpha = 0.5f)
                        3    -> colors.primary.copy(alpha = 0.75f)
                        else -> colors.primary
                    }
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(color)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Category Radar Chart
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun CategoryRadarChart(data: Map<String, Float>, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    var animationPlayed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animationPlayed = true }

    val animProgress by animateFloatAsState(
        targetValue = if (animationPlayed) 1f else 0f,
        animationSpec = tween(1500, easing = FastOutSlowInEasing),
        label = "radarAnim"
    )

    if (data.isEmpty() || data.size < 3) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("Not enough categories for radar chart", style = typo.caption.copy(color = colors.textMuted))
        }
        return
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = (size.minDimension / 2) * 0.8f

            val entries = data.entries.toList()
            val angleStep = (2 * Math.PI) / entries.size

            // Draw grid polygons (3 concentric rings)
            for (ring in 1..3) {
                val r = radius * (ring / 3f)
                val path = Path()
                for (i in entries.indices) {
                    val angle = i * angleStep - Math.PI / 2
                    val x = center.x + r * Math.cos(angle).toFloat()
                    val y = center.y + r * Math.sin(angle).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path = path, color = colors.outline.copy(alpha = 0.2f), style = Stroke(1f))
            }

            // Draw data polygon
            val dataPath = Path()
            val dataPoints = mutableListOf<Offset>()
            for (i in entries.indices) {
                val value = entries[i].value * animProgress // Animate value growing
                val angle = i * angleStep - Math.PI / 2
                val r = radius * value.coerceIn(0f, 1f)
                val x = center.x + r * Math.cos(angle).toFloat()
                val y = center.y + r * Math.sin(angle).toFloat()
                dataPoints.add(Offset(x, y))
                if (i == 0) dataPath.moveTo(x, y) else dataPath.lineTo(x, y)
                
                // Draw Label
                val labelR = radius * 1.25f
                val labelX = center.x + labelR * Math.cos(angle).toFloat()
                val labelY = center.y + labelR * Math.sin(angle).toFloat()
                
                val textPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.GRAY
                    textSize = 30f
                    textAlign = android.graphics.Paint.Align.CENTER
                }
                drawContext.canvas.nativeCanvas.drawText(
                    entries[i].key,
                    labelX,
                    labelY + 10f, // vertical offset
                    textPaint
                )
            }
            dataPath.close()

            // Fill polygon
            drawPath(
                path = dataPath,
                color = colors.primary.copy(alpha = 0.3f)
            )
            // Stroke polygon
            drawPath(
                path = dataPath,
                color = colors.primary,
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
            )
            // Draw points
            dataPoints.forEach { pt ->
                drawCircle(color = colors.primary, radius = 4.dp.toPx(), center = pt)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// TAB 5: ATTENDANCE — Class attendance tracking
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun AttendanceTabContent(uiState: StatsUiState) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screen)
            .padding(bottom = 100.dp)
    ) {
        if (uiState.classAttendance.isEmpty()) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🎓", style = typo.displayLarge)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "No attendance data yet.",
                            style = typo.headingMedium.copy(color = colors.textPrimary)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Mark college blocks as ✅ Present or ❌ Absent to start tracking.",
                            style = typo.bodyMedium.copy(color = colors.textSecondary, textAlign = TextAlign.Center),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        } else {
            // Summary stats row
            val totalClasses = uiState.classAttendance.sumOf { it.totalScheduled }
            val attended = uiState.classAttendance.sumOf { it.totalAttended }
            val overallPct = if (totalClasses > 0) (attended.toFloat() / totalClasses * 100) else 0f
            val atRisk = uiState.classAttendance.count { it.percentage < 75f }

            Row(modifier = Modifier.fillMaxWidth()) {
                AppCard(modifier = Modifier.weight(1f)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text("OVERALL", style = typo.eyebrow.copy(color = colors.textMuted))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${overallPct.toInt()}%",
                            style = typo.displayLarge.copy(
                                color = if (overallPct >= 75) colors.success else colors.danger,
                                letterSpacing = (-1).sp
                            )
                        )
                        Text("attendance", style = typo.caption.copy(color = colors.textSecondary))
                    }
                }
                Spacer(Modifier.width(10.dp))
                AppCard(modifier = Modifier.weight(1f)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text("AT RISK", style = typo.eyebrow.copy(color = colors.textMuted))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            atRisk.toString(),
                            style = typo.displayLarge.copy(
                                color = if (atRisk == 0) colors.success else colors.danger,
                                letterSpacing = (-1).sp
                            )
                        )
                        Text("subjects < 75%", style = typo.caption.copy(color = colors.textSecondary))
                    }
                }
            }

            Spacer(Modifier.height(Spacing.lg))

            // Class list sorted by percentage ascending (danger first)
            Text("SUBJECT BREAKDOWN", style = typo.eyebrow.copy(color = colors.textMuted))
            Spacer(Modifier.height(Spacing.sm))

            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    uiState.classAttendance
                        .sortedBy { it.percentage }
                        .forEachIndexed { index, stats ->
                            val isWarning = stats.percentage < 75f
                            val progressColor = if (isWarning) colors.danger else colors.success

                            var played by remember { mutableStateOf(false) }
                            LaunchedEffect(Unit) { played = true }
                            val animPct by animateFloatAsState(
                                targetValue = if (played) stats.percentage / 100f else 0f,
                                animationSpec = tween(900, delayMillis = index * 60, easing = FastOutSlowInEasing),
                                label = "attendBar"
                            )

                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        // Danger / Safe dot
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(RoundedCornerShape(Radius.full))
                                                .background(progressColor)
                                        )
                                        Text(
                                            text = stats.blockLabel,
                                            style = typo.bodyMedium.copy(
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${stats.percentage.toInt()}%",
                                        style = typo.monoNumbers.copy(
                                            color = progressColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }

                                Spacer(Modifier.height(4.dp))

                                Text(
                                    text = "${stats.totalAttended} / ${stats.totalScheduled} classes attended",
                                    style = typo.caption.copy(color = colors.textSecondary)
                                )

                                Spacer(Modifier.height(8.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(Radius.full))
                                        .background(colors.outline.copy(alpha = 0.2f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animPct)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(Radius.full))
                                            .background(
                                                androidx.compose.ui.graphics.Brush.horizontalGradient(
                                                    listOf(progressColor, progressColor.copy(alpha = 0.7f))
                                                )
                                            )
                                    )
                                }

                                // Warning badge if below threshold
                                if (isWarning) {
                                    Spacer(Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(colors.danger.copy(alpha = 0.10f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            "⚠ Below 75% — attendance at risk",
                                            style = typo.caption.copy(
                                                color = colors.danger,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }
                                }
                            }

                            if (index < uiState.classAttendance.lastIndex) {
                                HorizontalDivider(color = colors.outline.copy(alpha = 0.15f))
                            }
                        }
                }
            }
        }
    }
}

