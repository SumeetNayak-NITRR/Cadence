package com.sumeet.cadence.ui.screen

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sumeet.cadence.data.model.Goal
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.viewmodel.GoalsViewModel
import com.sumeet.cadence.ui.viewmodel.NorthStarNode

// ─── Data structures for Roadmap Tree ───────────────────────────────────────

data class TreeRowItem(
    val goal: Goal,
    val level: Int,           // 0: Big Goal, 1: Milestone, 2: Habit
    val hasChildren: Boolean, // To draw a downward spine from this node
    val isLastChild: Boolean, // Whether this is the last child of its parent
    val activeSpines: List<Boolean> // Spines from ancestors that pass completely through this row
)

private fun flattenTree(northStars: List<NorthStarNode>): List<TreeRowItem> {
    val result = mutableListOf<TreeRowItem>()
    
    northStars.forEach { ns ->
        val nsHasChildren = ns.outcomes.isNotEmpty()
        result.add(TreeRowItem(ns.goal, 0, nsHasChildren, true, emptyList()))
        
        val numOut = ns.outcomes.size
        ns.outcomes.forEachIndexed { outIdx, out ->
            val outIsLast = outIdx == numOut - 1
            val outHasChildren = out.focuses.isNotEmpty()
            val spine0Active = !outIsLast
            result.add(TreeRowItem(out.goal, 1, outHasChildren, outIsLast, listOf(spine0Active)))
            
            val numFoc = out.focuses.size
            out.focuses.forEachIndexed { focIdx, foc ->
                val focIsLast = focIdx == numFoc - 1
                val spine1Active = !focIsLast
                result.add(TreeRowItem(foc.goal, 2, false, focIsLast, listOf(spine0Active, spine1Active)))
            }
        }
    }
    return result
}

// ─── Display constants ───────────────────────────────────────────────────────
private fun typeTint(type: String, primary: Color) = when (type) {
    "northstar" -> primary
    "outcome"   -> Color(0xFF9B7FE8)
    "focus"     -> Color(0xFF4CAF8A)
    else        -> primary
}
private fun calculateProgress(goal: Goal): Float {
    val current = goal.currentValue ?: 0.0
    val target = goal.targetValue ?: 100.0
    return if (target > 0) (current / target).toFloat().coerceIn(0f, 1f) else 0f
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

    val categories by viewModel.categories.collectAsStateWithLifecycle()

    var showAddSheet by remember { mutableStateOf(false) }
    var addSheetInitialType by remember { mutableStateOf<String?>(null) }
    var addSheetInitialParent by remember { mutableStateOf<String?>(null) }
    
    var logProgressGoal by remember { mutableStateOf<Goal?>(null) }

    val treeItems = remember(uiState.northStars) { flattenTree(uiState.northStars) }

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { 
                    addSheetInitialType = null
                    addSheetInitialParent = null
                    showAddSheet = true 
                },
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
            // Header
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
                    Text("Roadmap", style = typo.headingLarge.copy(color = colors.textPrimary))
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
            } else if (treeItems.isEmpty()) {
                GoalsEmptyState(onAddGoal = { showAddSheet = true })
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        bottom = 120.dp
                    )
                ) {
                    // Start padding for the very first node
                    item { Spacer(Modifier.height(16.dp)) }
                    
                    items(treeItems) { item ->
                        RoadmapNodeRow(
                            item = item,
                            onGoalClick = onGoalClick,
                            onFocusNow = onFocusNow,
                            onLogProgress = { logProgressGoal = it },
                            onAddChild = { type, parentId ->
                                addSheetInitialType = type
                                addSheetInitialParent = parentId
                                showAddSheet = true
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddGoalBottomSheet(
            categories = categories,
            rawGoals = uiState.rawGoals,
            initialType = addSheetInitialType,
            initialParentId = addSheetInitialParent,
            onDismiss = { showAddSheet = false },
            onAdd = { title, type, parentId, target, category, startDate, targetDate, valueType, unit ->
                viewModel.addGoal(title, type, parentId, target, category, startDate, targetDate, valueType, unit)
                showAddSheet = false
            }
        )
    }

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
// Roadmap Tree Row drawing
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun RoadmapNodeRow(
    item: TreeRowItem,
    onGoalClick: (String) -> Unit,
    onFocusNow: (String) -> Unit,
    onLogProgress: (Goal) -> Unit,
    onAddChild: (type: String, parentId: String) -> Unit
) {
    val colors = LocalAppColors.current
    val progress = calculateProgress(item.goal)
    val isDone = progress >= 1f
    
    // Visual parameters
    val startX = 36.dp
    val indentStep = 32.dp
    val lineThickness = 3.dp
    val cornerRadius = 16.dp
    
    // We want the vertical center of the card to align with the horizontal lines.
    // We'll estimate the center based on padding and card height.
    // For simplicity, we assume the node "dot" or anchor is at a fixed Y from top.
    val anchorY = when (item.level) {
        0 -> 48.dp  // Big Goal card is taller
        1 -> 42.dp  // Milestone
        else -> 32.dp // Habit
    }
    
    val tintColor = if (isDone) Color(0xFF4CAF50) else typeTint(item.goal.type, colors.primary)
    val lineColor = colors.outline.copy(alpha = 0.3f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val sx = startX.toPx()
                val step = indentStep.toPx()
                val thick = lineThickness.toPx()
                val radius = cornerRadius.toPx()
                val cy = anchorY.toPx()
                
                // 1. Draw passing-through spines from ancestors
                item.activeSpines.forEachIndexed { spineLvl, isActive ->
                    if (isActive) {
                        val px = sx + spineLvl * step
                        drawLine(
                            color = lineColor,
                            start = Offset(px, 0f),
                            end = Offset(px, size.height),
                            strokeWidth = thick,
                            cap = StrokeCap.Round
                        )
                    }
                }
                
                val cx = sx + item.level * step
                
                // 2. Draw L-curve from parent spine (if level > 0)
                if (item.level > 0) {
                    val px = sx + (item.level - 1) * step
                    // Vertical line down to the curve start
                    drawLine(
                        color = lineColor,
                        start = Offset(px, 0f),
                        end = Offset(px, cy - radius),
                        strokeWidth = thick,
                        cap = StrokeCap.Round
                    )
                    // The curved corner
                    val path = Path().apply {
                        moveTo(px, cy - radius)
                        quadraticBezierTo(px, cy, px + radius, cy)
                        lineTo(cx - 16.dp.toPx(), cy) // line up to the card
                    }
                    drawPath(path, lineColor, style = Stroke(thick))
                }
                
                // 3. Draw downward spine for children (if has children)
                if (item.hasChildren) {
                    drawLine(
                        color = lineColor,
                        start = Offset(cx, cy),
                        end = Offset(cx, size.height),
                        strokeWidth = thick,
                        cap = StrokeCap.Round
                    )
                }
            }
            .padding(
                start = startX + (indentStep * item.level) - 16.dp, // -16dp to center the icon over the line
                end = Spacing.screen,
                bottom = if (item.level == 0) 24.dp else 12.dp
            )
    ) {
        // Node Content
        when (item.level) {
            0 -> RoadmapBigGoalNode(item.goal, progress, tintColor, onGoalClick, onAddChild)
            1 -> RoadmapMilestoneNode(item.goal, progress, tintColor, onGoalClick, onAddChild)
            2 -> RoadmapHabitNode(item.goal, progress, tintColor, onGoalClick, onFocusNow, onLogProgress)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Node Cards
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun RoadmapBigGoalNode(goal: Goal, progress: Float, color: Color, onClick: (String) -> Unit, onAddChild: (type: String, parentId: String) -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val isDone = progress >= 1f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceHigh)
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .clickable { onClick(goal.id) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Node Icon with Progress Ring
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { 1f },
                color = colors.outline.copy(alpha = 0.2f),
                strokeWidth = 3.dp,
                modifier = Modifier.size(56.dp)
            )
            val animProg by animateFloatAsState(progress, tween(800), label = "p")
            CircularProgressIndicator(
                progress = { animProg },
                color = color,
                strokeWidth = 3.dp,
                modifier = Modifier.size(56.dp)
            )
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(if (isDone) "✅" else "🎯", fontSize = 20.sp)
            }
        }
        
        Spacer(Modifier.width(16.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text("DESTINATION", style = typo.eyebrow.copy(color = color))
            Text(goal.label, style = typo.headingMedium.copy(color = colors.textPrimary))
            if (goal.targetDate != null) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(goal.targetDate, style = typo.caption.copy(color = colors.textSecondary))
                }
            }
        }
        
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${(progress * 100).toInt()}%", style = typo.bodyMedium.copy(color = color, fontWeight = FontWeight.Bold))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.1f))
                    .clickable { onAddChild("outcome", goal.id) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Milestone", tint = color, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun RoadmapMilestoneNode(goal: Goal, progress: Float, color: Color, onClick: (String) -> Unit, onAddChild: (type: String, parentId: String) -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val isDone = progress >= 1f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .border(1.dp, color.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            .clickable { onClick(goal.id) }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Node Icon
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { 1f },
                color = colors.outline.copy(alpha = 0.2f),
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(40.dp)
            )
            val animProg by animateFloatAsState(progress, tween(800), label = "p2")
            CircularProgressIndicator(
                progress = { animProg },
                color = color,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(40.dp)
            )
            Box(
                modifier = Modifier.size(32.dp).clip(CircleShape).background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(if (isDone) "✅" else "🏁", fontSize = 14.sp)
            }
        }
        
        Spacer(Modifier.width(12.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text("MILESTONE", style = typo.eyebrow.copy(color = color, fontSize = 9.sp))
            Text(goal.label, style = typo.bodyMedium.copy(color = colors.textPrimary), maxLines = 2)
        }
        
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${(progress * 100).toInt()}%", style = typo.caption.copy(color = color, fontWeight = FontWeight.SemiBold))
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.1f))
                    .clickable { onAddChild("focus", goal.id) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Habit", tint = color, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun RoadmapHabitNode(
    goal: Goal, 
    progress: Float, 
    color: Color, 
    onClick: (String) -> Unit,
    onFocusNow: (String) -> Unit,
    onLogProgress: (Goal) -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val isDone = progress >= 1f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface.copy(alpha = 0.5f))
            .border(1.dp, colors.outline.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
            .clickable { onClick(goal.id) }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Small Node Dot
        Box(
            modifier = Modifier.size(16.dp).clip(CircleShape).background(if (isDone) color else colors.surface),
            contentAlignment = Alignment.Center
        ) {
            if (!isDone) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(color.copy(alpha = 0.5f)))
            } else {
                Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.surface, modifier = Modifier.size(10.dp))
            }
        }
        
        Spacer(Modifier.width(12.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text(goal.label, style = typo.bodyMedium.copy(color = colors.textPrimary), maxLines = 1, overflow = TextOverflow.Ellipsis)
            // Mini progress bar
            val animProg by animateFloatAsState(progress, tween(600), label = "p3")
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier.fillMaxWidth(0.5f).height(2.dp).clip(RoundedCornerShape(Radius.full)).background(colors.outline.copy(alpha = 0.2f))
            ) {
                Box(Modifier.fillMaxWidth(animProg).height(2.dp).clip(RoundedCornerShape(Radius.full)).background(color))
            }
        }
        
        // Actions
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = 0.1f)).clickable { onLogProgress(goal) }.padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text("+ Log", style = typo.caption.copy(color = color, fontWeight = FontWeight.SemiBold))
            }
            Box(
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(colors.primary).clickable { onFocusNow(goal.id) }.padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text("▶", style = typo.caption.copy(color = colors.surface, fontWeight = FontWeight.Bold))
            }
        }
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
            Text("🗺️", fontSize = 56.sp)
            Text("Start Your Roadmap", style = typo.headingMedium.copy(color = colors.textPrimary), textAlign = TextAlign.Center)
            Text(
                "Create a Big Goal to act as your destination, then build the milestones to get there.",
                style = typo.bodyMedium.copy(color = colors.textSecondary),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onAddGoal,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(Radius.md),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = colors.surface)
                Spacer(Modifier.width(8.dp))
                Text("Add Destination", style = typo.labelLarge.copy(color = colors.surface, fontWeight = FontWeight.Bold))
            }
        }
    }
}
