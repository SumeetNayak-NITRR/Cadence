package com.sumeet.cadence.ui.screen

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.sumeet.cadence.data.model.Goal
import com.sumeet.cadence.data.model.Task
import com.sumeet.cadence.ui.theme.LocalAppColors
import com.sumeet.cadence.ui.theme.LocalAppTypography
import com.sumeet.cadence.ui.viewmodel.GoalDetailViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailScreen(
    navController: NavController,
    viewModel: GoalDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    val goal = uiState.goal

    if (goal == null) {
        Box(modifier = Modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.Center) {
            if (uiState.isLoading) {
                CircularProgressIndicator(color = colors.primary)
            } else {
                Text("Goal not found", style = typo.bodyMedium.copy(color = colors.textPrimary))
            }
        }
        return
    }

    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(goal.label, style = typo.headingMedium.copy(color = colors.textPrimary)) },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.generateRawTestingData() }) {
                        Text("🧪", fontSize = 18.sp)
                    }
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More Options", tint = colors.textPrimary)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(colors.surfaceHigh)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Goal", style = typo.bodyMedium.copy(color = colors.textPrimary)) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, tint = colors.textPrimary) },
                            onClick = {
                                showMenu = false
                                showEditDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Goal", style = typo.bodyMedium.copy(color = colors.danger)) },
                            leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = colors.danger) },
                            onClick = {
                                showMenu = false
                                showDeleteConfirm = true
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background
                )
            )
        },
        containerColor = colors.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                GoalHeader(goal = goal)
            }

            item {
                TodayProgressPanel(uiState = uiState)
            }

            item {
                GoalStatsGrid(uiState = uiState)
            }

            item {
                GoalBarChart(weeklyHistory = uiState.weeklyHistory)
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    WhatsLeftCard(
                        modifier = Modifier.weight(1f),
                        childGoals = uiState.childGoals,
                        onClickChild = { childId -> navController.navigate("goalDetail/$childId") }
                    )
                    DistractionCostCard(
                        modifier = Modifier.weight(1f),
                        distractionCost = uiState.distractionCostHours,
                        goalCategory = goal.category ?: "this goal"
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val childTitle = when(goal.type) {
                        "northstar" -> "MILESTONES"
                        "outcome" -> "DAILY HABITS"
                        else -> "SUB-GOALS"
                    }
                    Text(childTitle, style = typo.labelMedium.copy(color = colors.textSecondary))
                }
            }

            items(uiState.childGoals, key = { it.id }) { child ->
                ChildGoalRow(
                    goal = child,
                    onClick = { navController.navigate("goalDetail/${child.id}") }
                )
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Goal", style = typo.headingMedium.copy(color = colors.textPrimary)) },
            text = { Text("Are you sure you want to delete this goal? This action cannot be undone.", style = typo.bodyMedium.copy(color = colors.textSecondary)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.deleteGoal(onDeleted = {
                        navController.navigateUp()
                    })
                }) {
                    Text("Delete", style = typo.labelLarge.copy(color = colors.danger))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", style = typo.labelLarge.copy(color = colors.textPrimary))
                }
            },
            containerColor = colors.surfaceHigh
        )
    }

    if (showEditDialog) {
        EditGoalDialog(
            goal = goal,
            onDismiss = { showEditDialog = false },
            onSave = { label, category, targetDate, targetValue ->
                viewModel.updateGoal(label, category, targetDate, targetValue)
                showEditDialog = false
            }
        )
    }
}

@Composable
fun EditGoalDialog(
    goal: Goal,
    onDismiss: () -> Unit,
    onSave: (label: String, category: String, targetDate: String, targetValue: Double) -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    var label by remember { mutableStateOf(goal.label) }
    var category by remember { mutableStateOf(goal.category ?: "") }
    var targetDate by remember { mutableStateOf(goal.targetDate ?: "") }
    var targetValueStr by remember { mutableStateOf(goal.targetValue?.toString() ?: "100.0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Goal", style = typo.headingMedium.copy(color = colors.textPrimary)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Goal Title") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary)
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (Optional)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary)
                )
                OutlinedTextField(
                    value = targetDate,
                    onValueChange = { targetDate = it },
                    label = { Text("Target Date (Optional)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary)
                )
                OutlinedTextField(
                    value = targetValueStr,
                    onValueChange = { targetValueStr = it },
                    label = { Text("Target Value") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val tv = targetValueStr.toDoubleOrNull() ?: 100.0
                    onSave(label, category, targetDate, tv)
                },
                enabled = label.isNotBlank()
            ) {
                Text("Save", style = typo.labelLarge.copy(color = colors.primary))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", style = typo.labelLarge.copy(color = colors.textPrimary))
            }
        },
        containerColor = colors.surfaceHigh
    )
}

@Composable
fun GoalHeader(goal: Goal) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    val progress = if (goal.targetValue != null && goal.targetValue > 0) {
        (goal.currentValue ?: 0.0) / goal.targetValue
    } else {
        0.0
    }
    
    val targetDate = goal.targetDate ?: "No date"

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Circular Progress
        Box(
            modifier = Modifier.size(100.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(80.dp)) {
                drawArc(
                    color = colors.outline,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = colors.primary,
                    startAngle = -90f,
                    sweepAngle = (progress * 360f).toFloat(),
                    useCenter = false,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(
                if (progress >= 1.0) "complete" else "${(progress * 100).roundToInt()}%",
                style = typo.caption.copy(color = colors.textSecondary)
            )
        }
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Column {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (goal.category != null) {
                    BadgePill(text = goal.category, color = Color(0xFF0F5132), textColor = Color(0xFFC3E6CB))
                }
                if (goal.active) {
                    BadgePill(text = "Active", color = Color(0xFF084298), textColor = Color(0xFFCFE2FF))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Target: $targetDate", style = typo.bodyMedium.copy(color = colors.textSecondary))
        }
    }
}

@Composable
fun BadgePill(text: String, color: Color, textColor: Color) {
    val typo = LocalAppTypography.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(color)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(text, style = typo.caption.copy(color = textColor, fontWeight = FontWeight.Bold))
    }
}

@Composable
fun TodayProgressPanel(uiState: com.sumeet.cadence.ui.viewmodel.GoalDetailUiState) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val goal = uiState.goal ?: return

    val paceColor = when (uiState.paceStatus) {
        com.sumeet.cadence.ui.viewmodel.PaceStatus.AHEAD    -> androidx.compose.ui.graphics.Color(0xFF4CAF50)
        com.sumeet.cadence.ui.viewmodel.PaceStatus.ON_TRACK -> androidx.compose.ui.graphics.Color(0xFF4CAF50)
        com.sumeet.cadence.ui.viewmodel.PaceStatus.BEHIND   -> androidx.compose.ui.graphics.Color(0xFFEF5350)
        com.sumeet.cadence.ui.viewmodel.PaceStatus.UNKNOWN  -> colors.textMuted
    }
    val paceLabel = when (uiState.paceStatus) {
        com.sumeet.cadence.ui.viewmodel.PaceStatus.AHEAD    -> "Ahead of schedule"
        com.sumeet.cadence.ui.viewmodel.PaceStatus.ON_TRACK -> "On track"
        com.sumeet.cadence.ui.viewmodel.PaceStatus.BEHIND   -> "Behind — pick up the pace"
        com.sumeet.cadence.ui.viewmodel.PaceStatus.UNKNOWN  -> "Log sessions to get insights"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                    listOf(colors.primary.copy(alpha = 0.12f), colors.primary.copy(alpha = 0.04f))
                )
            )
            .border(1.dp, colors.primary.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Today's focus
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("TODAY'S PROGRESS", style = typo.caption.copy(color = colors.textMuted))
                    Spacer(Modifier.height(2.dp))
                    val todayH = uiState.todayFocusMin / 60
                    val todayM = uiState.todayFocusMin % 60
                    val todayText = if (todayH > 0) "${todayH}h ${todayM}m" else "${todayM}m"
                    val needed = uiState.dailyTargetMin
                    Text(
                        text = if (uiState.todayFocusMin == 0) "Nothing logged yet today"
                               else "$todayText focused",
                        style = typo.headingMedium.copy(color = colors.textPrimary)
                    )
                    if (needed > 0) {
                        val neededH = needed / 60
                        val neededM = needed % 60
                        val neededStr = if (neededH > 0) "${neededH}h ${neededM}m" else "${neededM}m"
                        Text(
                            text = "Goal: $neededStr/day to hit target",
                            style = typo.caption.copy(color = colors.textSecondary)
                        )
                    }
                }
                // ETA badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("ETA", style = typo.caption.copy(color = colors.textMuted))
                        Text(uiState.etaString, style = typo.labelLarge.copy(color = colors.primary, fontWeight = FontWeight.Bold))
                    }
                }
            }

            // Today's mini progress bar
            if (uiState.dailyTargetMin > 0) {
                val todayFraction = (uiState.todayFocusMin.toFloat() / uiState.dailyTargetMin).coerceIn(0f, 1f)
                var played by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { played = true }
                val animFrac by animateFloatAsState(
                    targetValue = if (played) todayFraction else 0f,
                    animationSpec = tween(900, easing = FastOutSlowInEasing),
                    label = "todayBar"
                )
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Today", style = typo.caption.copy(color = colors.textMuted))
                        Text("${(todayFraction * 100).toInt()}% of daily target",
                            style = typo.caption.copy(color = colors.textMuted))
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.outline.copy(alpha = 0.2f))
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(animFrac).height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.primary)
                        )
                    }
                }
            }

            // Pace status pill
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier.size(8.dp).clip(CircleShape)
                        .background(paceColor)
                )
                Text(paceLabel, style = typo.caption.copy(color = paceColor, fontWeight = FontWeight.SemiBold))
            }
        }
    }
}

@Composable
fun GoalStatsGrid(uiState: com.sumeet.cadence.ui.viewmodel.GoalDetailUiState) {
    val goal = uiState.goal ?: return
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Time Invested
        StatCard(
            modifier = Modifier.weight(1f),
            title = "TIME INVESTED",
            value = "${String.format("%.1f", uiState.totalHoursInvested)}h",
            subtitle = "${String.format("%.1f", uiState.hoursThisWeek)}h this week",
            bottomText = "${String.format("%.1f", uiState.hoursLastWeek)}h vs last week"
        )
        // Milestones
        StatCard(
            modifier = Modifier.weight(1f),
            title = "MILESTONES",
            value = "${uiState.milestonesCompleted}/${uiState.milestonesTotal}",
            subtitle = "Completed",
            bottomText = "${uiState.milestonesTotal - uiState.milestonesCompleted} remaining"
        )
    }
    
    Spacer(modifier = Modifier.height(16.dp))
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Consistency
        StatCard(
            modifier = Modifier.weight(1f),
            title = "CONSISTENCY",
            value = "${uiState.consistency.roundToInt()}%",
            subtitle = "${uiState.consistencyBlocks}/7 blocks this week",
            bottomText = ""
        )
        
        // ETA from ViewModel
        StatCard(
            modifier = Modifier.weight(1f),
            title = uiState.goal?.unit?.uppercase() ?: "PROGRESS",
            value = "${uiState.goal?.currentValue?.roundToInt()}/${uiState.goal?.targetValue?.roundToInt()}",
            subtitle = "Target",
            bottomText = "ETA ${uiState.etaString}"
        )
    }
}

@Composable
fun StatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    bottomText: String
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .padding(16.dp)
    ) {
        Column {
            Text(title, style = typo.caption.copy(color = colors.textSecondary))
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, style = typo.headingLarge.copy(color = colors.textPrimary, fontSize = 28.sp))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, style = typo.bodyMedium.copy(color = colors.textSecondary))
            Spacer(modifier = Modifier.height(8.dp))
            if (bottomText.isNotEmpty()) {
                Text(bottomText, style = typo.caption.copy(color = colors.textMuted))
            }
        }
    }
}

@Composable
fun GoalBarChart(weeklyHistory: List<com.sumeet.cadence.ui.viewmodel.WeeklyStats>) {
    if (weeklyHistory.isEmpty()) return
    
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    val maxHours = weeklyHistory.maxOfOrNull { it.hours }?.coerceAtLeast(1.0) ?: 1.0
    val avgHours = weeklyHistory.map { it.hours }.average()
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .padding(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("HOURS INVESTED — LAST 8 WEEKS", style = typo.caption.copy(color = colors.textSecondary))
                Text(
                    "Avg ${String.format("%.1f", avgHours)}h · Best ${String.format("%.1f", maxHours)}h", 
                    style = typo.caption.copy(color = colors.textMuted)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            
            Canvas(modifier = Modifier.fillMaxWidth().height(80.dp)) {
                val barWidth = size.width / (weeklyHistory.size * 2f)
                val spacing = barWidth
                
                weeklyHistory.forEachIndexed { index, stat ->
                    val barHeight = (stat.hours / maxHours).toFloat() * size.height
                    val x = index * (barWidth + spacing) + spacing / 2
                    
                    val color = if (index == weeklyHistory.lastIndex) colors.primary else Color.DarkGray
                    
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(4.dp.toPx())
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                weeklyHistory.forEach { stat ->
                    Text(stat.weekLabel, style = typo.caption.copy(color = colors.textMuted, fontSize = 10.sp))
                }
            }
        }
    }
}

@Composable
fun WhatsLeftCard(
    modifier: Modifier = Modifier,
    childGoals: List<Goal>,
    onClickChild: (String) -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    val incomplete = childGoals.filter { (it.currentValue ?: 0.0) < (it.targetValue ?: 100.0) }.take(2)
    
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .padding(16.dp)
    ) {
        Column {
            Text("NEXT STEP", style = typo.caption.copy(color = colors.textSecondary))
            Spacer(modifier = Modifier.height(12.dp))
            if (incomplete.isEmpty()) {
                Text("All steps completed!", style = typo.bodyMedium.copy(color = colors.textPrimary))
            } else {
                incomplete.forEach { child ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onClickChild(child.id) }.padding(vertical = 4.dp)
                    ) {
                        Icon(Icons.Outlined.Circle, contentDescription = "Todo", modifier = Modifier.size(16.dp), tint = colors.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(child.label, style = typo.bodyMedium.copy(color = colors.textPrimary))
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text("At your current pace", style = typo.caption.copy(color = colors.textMuted))
            Text("On track", style = typo.caption.copy(color = Color(0xFF0F5132), fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
fun DistractionCostCard(
    modifier: Modifier = Modifier,
    distractionCost: Double,
    goalCategory: String
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .padding(16.dp)
    ) {
        Column {
            Text("DISTRACTION COST THIS WEEK", style = typo.caption.copy(color = colors.textSecondary))
            Spacer(modifier = Modifier.height(12.dp))
            Text("${String.format("%.1f", distractionCost)}h", style = typo.headingLarge.copy(color = Color(0xFFDC3545), fontSize = 28.sp))
            Text("lost to apps during goal blocks", style = typo.bodyMedium.copy(color = colors.textSecondary))
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF421C1C))
                    .padding(8.dp)
            ) {
                Text("Recovering this = +${String.format("%.1f", distractionCost)}h/week toward $goalCategory", style = typo.caption.copy(color = Color(0xFFDC3545)))
            }
        }
    }
}

@Composable
fun ChildGoalRow(goal: Goal, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    val isDone = (goal.currentValue ?: 0.0) >= (goal.targetValue ?: 100.0)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isDone) Icons.Outlined.CheckCircle else Icons.Outlined.Circle,
            contentDescription = "Status",
            tint = if (isDone) colors.textSecondary else colors.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = goal.label,
            style = typo.bodyLarge.copy(
                color = if (isDone) colors.textSecondary else colors.textPrimary,
                textDecoration = if (isDone) TextDecoration.LineThrough else null
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (isDone) "Done" else "View",
            style = typo.caption.copy(color = if (isDone) colors.textSecondary else colors.primary)
        )
    }
}
