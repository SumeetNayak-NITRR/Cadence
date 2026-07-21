package com.sumeet.cadence.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sumeet.cadence.data.model.Goal
import com.sumeet.cadence.ui.component.AppCard
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.viewmodel.GoalsViewModel
import com.sumeet.cadence.ui.viewmodel.NorthStarNode

// ─── Display constants (internal types stay the same in DB) ──────────────────
private fun typeLabel(type: String) = when (type) {
    "northstar" -> "Big Goal"
    "outcome"   -> "Milestone"
    "focus"     -> "Daily Habit"
    else        -> type
}
private fun typeEmoji(type: String) = when (type) {
    "northstar" -> "🎯"
    "outcome"   -> "🏁"
    "focus"     -> "🔁"
    else        -> "•"
}
private fun typeTint(type: String, primary: Color) = when (type) {
    "northstar" -> primary
    "outcome"   -> Color(0xFF9B7FE8)
    "focus"     -> Color(0xFF4CAF8A)
    else        -> primary
}

// ─────────────────────────────────────────────────────────────────────────────
// Root Screen
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun GoalsScreen(
    onBack: () -> Unit,
    onGoalClick: (String) -> Unit,
    onFocusNow: (String) -> Unit,
    viewModel: GoalsViewModel = hiltViewModel()
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showAddSheet by remember { mutableStateOf(false) }
    var logProgressGoal by remember { mutableStateOf<Goal?>(null) }

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = colors.primary,
                contentColor = colors.surface,
                shape = CircleShape
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Goal", modifier = Modifier.size(24.dp))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ── Header ───────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.md, end = Spacing.screen, top = 52.dp, bottom = Spacing.lg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text("← Back", style = typo.labelLarge.copy(color = colors.primary))
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Goals", style = typo.headingLarge.copy(color = colors.textPrimary))
                    Text(
                        text = "${uiState.rawGoals.count { it.active }} active goals",
                        style = typo.caption.copy(color = colors.textSecondary)
                    )
                }
            }

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.primary)
                }
            } else if (uiState.northStars.isEmpty()) {
                GoalsEmptyState(onAddGoal = { showAddSheet = true })
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        bottom = 100.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.northStars) { nsNode ->
                        BigGoalCard(
                            node = nsNode,
                            onGoalClick = onGoalClick,
                            onFocusNow = onFocusNow,
                            onLogProgress = { logProgressGoal = it }
                        )
                    }
                }
            }
        }
    }

    // ── Add Goal Bottom Sheet ─────────────────────────────────────────────────
    if (showAddSheet) {
        AddGoalBottomSheet(
            rawGoals = uiState.rawGoals,
            onDismiss = { showAddSheet = false },
            onAdd = { title, type, parentId, target, category, startDate, targetDate, valueType, unit ->
                viewModel.addGoal(title, type, parentId, target, category, startDate, targetDate, valueType, unit)
                showAddSheet = false
            }
        )
    }

    // ── Log Progress Bottom Sheet ─────────────────────────────────────────────
    logProgressGoal?.let { goal ->
        LogProgressBottomSheet(
            goal = goal,
            onDismiss = { logProgressGoal = null },
            onLog = { amount ->
                viewModel.logProgress(goal, amount)
                logProgressGoal = null
            }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Empty State
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun GoalsEmptyState(onAddGoal: () -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(horizontal = 40.dp)
        ) {
            Text("🎯", fontSize = 56.sp)
            Text(
                "Set your first Big Goal",
                style = typo.headingMedium.copy(color = colors.textPrimary),
                textAlign = TextAlign.Center
            )
            Text(
                "What do you want to achieve? Start with the big picture — everything else flows from there.",
                style = typo.bodyMedium.copy(color = colors.textSecondary),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            // How it works hint
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    "🎯 Big Goal — Your ambitious destination",
                    "🏁 Milestone — Major checkpoints along the way",
                    "🔁 Daily Habit — What you do every day to get there"
                ).forEach { step ->
                    Text(step, style = typo.bodyMedium.copy(color = colors.textPrimary))
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = onAddGoal,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(Radius.md),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = colors.surface)
                Spacer(Modifier.width(8.dp))
                Text("Add My First Goal", style = typo.labelLarge.copy(color = colors.surface, fontWeight = FontWeight.Bold))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Big Goal Card (expandable)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun BigGoalCard(
    node: NorthStarNode,
    onGoalClick: (String) -> Unit,
    onFocusNow: (String) -> Unit,
    onLogProgress: (Goal) -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val goal = node.goal
    val progress = calculateGoalProgress(goal)
    val isDone = progress >= 1f
    val tint = typeTint("northstar", colors.primary)

    var expanded by remember { mutableStateOf(true) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "arrow"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        // ── Big Goal Header Card ─────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(if (expanded && node.outcomes.isNotEmpty()) 16.dp else 16.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(tint.copy(alpha = 0.15f), colors.surface)
                    )
                )
                .border(1.dp, tint.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .clickable { onGoalClick(goal.id) }
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Type badge
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tint.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🎯", fontSize = 20.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "BIG GOAL",
                            style = typo.eyebrow.copy(color = tint, letterSpacing = 0.5.sp)
                        )
                        Text(
                            goal.label,
                            style = typo.bodyLarge.copy(color = colors.textPrimary, fontWeight = FontWeight.SemiBold),
                            maxLines = 2
                        )
                    }
                    // Expand toggle
                    if (node.outcomes.isNotEmpty()) {
                        IconButton(onClick = { expanded = !expanded }) {
                            Icon(
                                Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Expand",
                                tint = colors.textMuted,
                                modifier = Modifier.rotate(arrowRotation)
                            )
                        }
                    }
                }

                // Progress bar
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${node.outcomes.size} milestones",
                            style = typo.caption.copy(color = colors.textSecondary)
                        )
                        Text(
                            "${(progress * 100).toInt()}%",
                            style = typo.monoNumbers.copy(color = if (isDone) Color(0xFF4CAF50) else tint)
                        )
                    }
                    val animProg by animateFloatAsState(progress, tween(700), label = "prog")
                    Box(
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                            .clip(RoundedCornerShape(Radius.full))
                            .background(colors.outline.copy(alpha = 0.2f))
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(animProg).height(6.dp)
                                .clip(RoundedCornerShape(Radius.full))
                                .background(if (isDone) Color(0xFF4CAF50) else tint)
                        )
                    }
                }

                // Meta info row (category, deadline)
                if (goal.category != null || goal.targetDate != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        goal.category?.let { cat ->
                            MetaPill(text = cat, icon = Icons.Outlined.Label, color = tint)
                        }
                        goal.targetDate?.let { date ->
                            MetaPill(text = "Due $date", icon = Icons.Outlined.CalendarToday, color = colors.textSecondary)
                        }
                    }
                }
            }
        }

        // ── Milestones (expandable) ───────────────────────────────────────
        AnimatedVisibility(
            visible = expanded && node.outcomes.isNotEmpty(),
            enter = expandVertically(tween(250)),
            exit = shrinkVertically(tween(250))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                node.outcomes.forEach { outcomeNode ->
                    MilestoneCard(
                        node = outcomeNode,
                        onGoalClick = onGoalClick,
                        onFocusNow = onFocusNow,
                        onLogProgress = onLogProgress
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Milestone Card (expandable)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MilestoneCard(
    node: com.sumeet.cadence.ui.viewmodel.OutcomeNode,
    onGoalClick: (String) -> Unit,
    onFocusNow: (String) -> Unit,
    onLogProgress: (Goal) -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val goal = node.goal
    val progress = calculateGoalProgress(goal)
    val isDone = progress >= 1f
    val tint = typeTint("outcome", colors.primary)

    var expanded by remember { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "mArrow"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .border(1.dp, tint.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                .clickable { onGoalClick(goal.id) }
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🏁", fontSize = 18.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "MILESTONE",
                            style = typo.eyebrow.copy(color = tint, fontSize = 9.sp)
                        )
                        Text(
                            goal.label,
                            style = typo.bodyMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium),
                            maxLines = 2
                        )
                    }
                    Text(
                        "${(progress * 100).toInt()}%",
                        style = typo.monoNumbers.copy(
                            color = if (isDone) Color(0xFF4CAF50) else tint,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    if (node.focuses.isNotEmpty()) {
                        Icon(
                            Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(20.dp).rotate(arrowRotation).clickable { expanded = !expanded }
                        )
                    }
                }

                val animProg by animateFloatAsState(progress, tween(700), label = "mProg")
                Box(
                    modifier = Modifier.fillMaxWidth().height(4.dp)
                        .clip(RoundedCornerShape(Radius.full))
                        .background(colors.outline.copy(alpha = 0.2f))
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(animProg).height(4.dp)
                            .clip(RoundedCornerShape(Radius.full))
                            .background(if (isDone) Color(0xFF4CAF50) else tint)
                    )
                }

                if (goal.targetDate != null) {
                    MetaPill(
                        text = "Due ${goal.targetDate}",
                        icon = Icons.Outlined.CalendarToday,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // ── Daily Habits ──────────────────────────────────────────────────
        AnimatedVisibility(
            visible = expanded && node.focuses.isNotEmpty(),
            enter = expandVertically(tween(200)),
            exit = shrinkVertically(tween(200))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                node.focuses.forEach { focusNode ->
                    DailyHabitRow(
                        goal = focusNode.goal,
                        onGoalClick = onGoalClick,
                        onFocusNow = onFocusNow,
                        onLogProgress = onLogProgress
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Daily Habit Row
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DailyHabitRow(
    goal: Goal,
    onGoalClick: (String) -> Unit,
    onFocusNow: (String) -> Unit,
    onLogProgress: (Goal) -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val progress = calculateGoalProgress(goal)
    val isDone = progress >= 1f
    val tint = typeTint("focus", colors.primary)

    AppCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onGoalClick(goal.id) }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("🔁", fontSize = 16.sp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    goal.label,
                    style = typo.bodyMedium.copy(color = colors.textPrimary),
                    maxLines = 1
                )
                // mini progress bar
                val animProg by animateFloatAsState(progress, tween(600), label = "fProg")
                Box(
                    modifier = Modifier.fillMaxWidth().height(3.dp)
                        .clip(RoundedCornerShape(Radius.full))
                        .background(colors.outline.copy(alpha = 0.2f))
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(animProg).height(3.dp)
                            .clip(RoundedCornerShape(Radius.full))
                            .background(if (isDone) Color(0xFF4CAF50) else tint)
                    )
                }
            }

            // Action buttons
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // Log Progress button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(tint.copy(alpha = 0.12f))
                        .clickable { onLogProgress(goal) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("+ Log", style = typo.caption.copy(color = tint, fontWeight = FontWeight.SemiBold))
                }
                // Focus Now button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.primary)
                        .clickable { onFocusNow(goal.id) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("▶", style = typo.caption.copy(color = colors.surface, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Helpers
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MetaPill(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color) {
    val typo = LocalAppTypography.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(Radius.full))
            .background(color.copy(alpha = 0.1f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(11.dp))
        Text(text, style = typo.caption.copy(color = color, fontSize = 11.sp))
    }
}

private fun calculateGoalProgress(goal: Goal): Float {
    val current = goal.currentValue ?: 0.0
    val target = goal.targetValue ?: 100.0
    return if (target > 0) (current / target).toFloat().coerceIn(0f, 1f) else 0f
}
