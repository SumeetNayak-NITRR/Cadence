package com.sumeet.cadence.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sumeet.cadence.data.model.Goal
import com.sumeet.cadence.ui.component.AppCard
import com.sumeet.cadence.ui.component.AppProgressBar
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.viewmodel.GoalsViewModel
import com.sumeet.cadence.ui.viewmodel.NorthStarNode
import com.sumeet.cadence.ui.viewmodel.OutcomeNode

@OptIn(ExperimentalMaterial3Api::class)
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
    val scope = rememberCoroutineScope()
    
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = colors.primary,
                contentColor = colors.surface
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Goal")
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
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.md, end = Spacing.screen, top = 52.dp, bottom = Spacing.lg)
            ) {
                TextButton(onClick = onBack) {
                    Text("← Back", style = typo.labelLarge.copy(color = colors.primary))
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "North Star",
                        style = typo.headingLarge.copy(color = colors.textPrimary)
                    )
                    Text(
                        text = "Long-term vision framework",
                        style = typo.caption.copy(color = colors.textSecondary)
                    )
                }
            }

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.primary)
                }
            } else if (uiState.northStars.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No North Star goals set. Tap + to begin.", style = typo.bodyLarge.copy(color = colors.textSecondary))
                }
            } else {
                val pagerState = rememberPagerState(pageCount = { uiState.northStars.size })

                ScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = colors.background,
                    contentColor = colors.primary,
                    edgePadding = Spacing.screen,
                    divider = {},
                    indicator = { tabPositions ->
                        if (pagerState.currentPage < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                                color = colors.primary
                            )
                        }
                    }
                ) {
                    uiState.northStars.forEachIndexed { index, ns ->
                        Tab(
                            selected = pagerState.currentPage == index,
                            onClick = { 
                                scope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            },
                            text = { Text(ns.goal.label, style = typo.labelMedium.copy(fontWeight = FontWeight.Bold)) }
                        )
                    }
                }
                
                Spacer(Modifier.height(16.dp))

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val nsNode = uiState.northStars[page]
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = Spacing.screen),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xl)
                    ) {
                        item {
                            NorthStarTree(
                                node = nsNode,
                                onIncrement = { viewModel.incrementProgress(it) },
                                onGoalClick = onGoalClick,
                                onFocusNow = onFocusNow
                            )
                        }
                        item { Spacer(Modifier.height(80.dp)) } // FAB padding
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddGoalDialog(
            rawGoals = uiState.rawGoals,
            onDismiss = { showAddDialog = false },
            onAdd = { title, type, parentId, target ->
                viewModel.addGoal(title, type, parentId, target)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun NorthStarTree(node: NorthStarNode, onIncrement: (Goal) -> Unit, onGoalClick: (String) -> Unit, onFocusNow: (String) -> Unit) {
    val waypoints = mutableListOf<GoalWaypoint>()
    waypoints.add(GoalWaypoint(node.goal, "northstar", node.outcomes.isEmpty()))
    
    node.outcomes.forEachIndexed { oIndex, outcomeNode ->
        val isLastOutcome = oIndex == node.outcomes.lastIndex
        waypoints.add(GoalWaypoint(outcomeNode.goal, "outcome", isLastOutcome && outcomeNode.focuses.isEmpty()))
        
        outcomeNode.focuses.forEachIndexed { fIndex, focusNode ->
            val isLastFocus = isLastOutcome && fIndex == outcomeNode.focuses.lastIndex
            waypoints.add(GoalWaypoint(focusNode.goal, "focus", isLastFocus))
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        waypoints.forEachIndexed { index, waypoint ->
            WaypointRow(
                waypoint = waypoint,
                isFirst = index == 0,
                onIncrement = { onIncrement(waypoint.goal) },
                onClick = { onGoalClick(waypoint.goal.id) },
                onFocusNow = { onFocusNow(waypoint.goal.id) }
            )
        }
    }
}

data class GoalWaypoint(
    val goal: Goal,
    val type: String,
    val isLast: Boolean
)

@Composable
private fun WaypointRow(
    waypoint: GoalWaypoint,
    isFirst: Boolean,
    onIncrement: () -> Unit,
    onClick: () -> Unit,
    onFocusNow: () -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val progress = calculateProgress(waypoint.goal)
    val isDone = progress >= 1f
    val isStarted = progress > 0f && progress < 1f

    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        // Roadmap Path Graphics
        Box(
            modifier = Modifier.width(48.dp).fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            // Vertical Line
            Canvas(modifier = Modifier.fillMaxSize()) {
                val lineThickness = 4.dp.toPx()
                val topOffset = if (isFirst) size.height / 2 else 0f
                val bottomOffset = if (waypoint.isLast) size.height / 2 else size.height
                
                drawLine(
                    color = colors.primary.copy(alpha = 0.3f),
                    start = androidx.compose.ui.geometry.Offset(size.width / 2, topOffset),
                    end = androidx.compose.ui.geometry.Offset(size.width / 2, bottomOffset),
                    strokeWidth = lineThickness,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
            
            // Node Icon with visual momentum glow if started
            Box(
                modifier = Modifier
                    .padding(top = 24.dp)
                    .size(if (waypoint.type == "northstar") 32.dp else if (waypoint.type == "outcome") 24.dp else 16.dp)
                    .clip(CircleShape)
                    .background(if (isDone) colors.success else if (isStarted) colors.primary else colors.surfaceHigh)
                    .border(2.dp, if (isStarted) colors.primary.copy(alpha = 0.5f) else colors.background, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (waypoint.type == "northstar") {
                    Icon(Icons.Outlined.Star, contentDescription = null, tint = colors.surface, modifier = Modifier.size(16.dp))
                } else if (waypoint.type == "outcome" && isDone) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = colors.surface, modifier = Modifier.size(12.dp))
                }
            }
        }
        
        // Waypoint Card
        Box(modifier = Modifier.weight(1f).padding(vertical = 8.dp).padding(bottom = if (waypoint.type == "northstar") 16.dp else 0.dp)) {
            AppCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onClick,
                cornerRadius = if (waypoint.type == "northstar") Radius.lg else Radius.md
            ) {
                Column(modifier = Modifier.padding(if (waypoint.type == "northstar") 16.dp else 12.dp)) {
                    if (waypoint.type == "northstar") {
                        Text("NORTH STAR", style = typo.eyebrow.copy(color = colors.primary))
                        Spacer(Modifier.height(4.dp))
                    } else if (waypoint.type == "outcome") {
                        Text("OUTCOME", style = typo.caption.copy(color = colors.textMuted))
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = waypoint.goal.label,
                            style = if (waypoint.type == "northstar") typo.headingMedium.copy(color = colors.textPrimary) 
                                    else typo.bodyLarge.copy(color = colors.textPrimary, fontWeight = if (waypoint.type == "outcome") FontWeight.SemiBold else FontWeight.Normal),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("${(progress * 100).toInt()}%", style = typo.monoNumbers.copy(color = colors.textSecondary))
                    }
                    
                    Spacer(Modifier.height(12.dp))
                    AppProgressBar(progress = progress, color = if (isDone) colors.success else colors.primary)
                    
                    if (waypoint.type == "focus" && !isDone) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🚀 Focus Now",
                                style = typo.labelMedium.copy(color = colors.surface, fontWeight = FontWeight.Bold),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(Radius.full))
                                    .background(colors.primary)
                                    .clickable { onFocusNow() }
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                            Text(
                                text = "+ Log Manually",
                                style = typo.labelMedium.copy(color = colors.primary),
                                modifier = Modifier
                                    .clickable { onIncrement() }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun calculateProgress(goal: Goal): Float {
    val current = goal.currentValue ?: 0.0
    val target = goal.targetValue ?: 100.0
    return if (target > 0) (current / target).toFloat().coerceIn(0f, 1f) else 0f
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddGoalDialog(
    rawGoals: List<Goal>,
    onDismiss: () -> Unit,
    onAdd: (title: String, type: String, parentId: String?, target: Double) -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("northstar") } // northstar, outcome, focus
    var parentId by remember { mutableStateOf<String?>(null) }
    
    val possibleParents = when (type) {
        "outcome" -> rawGoals.filter { it.type == "northstar" }
        "focus" -> rawGoals.filter { it.type == "outcome" }
        else -> emptyList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceHigh,
        title = { Text("New Goal Node", style = typo.headingMedium.copy(color = colors.textPrimary)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Type Selector
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("northstar" to "North Star", "outcome" to "Outcome", "focus" to "Focus").forEach { (id, label) ->
                        val isSelected = type == id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) colors.primary else colors.surface)
                                .clickable { 
                                    type = id
                                    parentId = null 
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, style = typo.labelMedium.copy(color = if (isSelected) colors.surface else colors.textPrimary))
                        }
                    }
                }

                // Title Input
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.outline
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Parent Selector (if applicable)
                if (type != "northstar") {
                    Column {
                        Text("Parent Node", style = typo.labelMedium.copy(color = colors.textSecondary))
                        Spacer(Modifier.height(4.dp))
                        if (possibleParents.isEmpty()) {
                            Text("No valid parents exist. Create one first.", style = typo.caption.copy(color = colors.danger))
                        } else {
                            possibleParents.forEach { parentGoal ->
                                val isSelected = parentId == parentGoal.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) colors.primary.copy(alpha = 0.2f) else colors.surface)
                                        .clickable { parentId = parentGoal.id }
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { parentId = parentGoal.id },
                                        colors = RadioButtonDefaults.colors(selectedColor = colors.primary, unselectedColor = colors.textMuted)
                                    )
                                    Text(parentGoal.label, style = typo.bodyMedium.copy(color = colors.textPrimary))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(title, type, parentId, 100.0) },
                enabled = title.isNotBlank() && (type == "northstar" || parentId != null)
            ) {
                Text("Create", style = typo.labelLarge.copy(color = colors.primary))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", style = typo.labelLarge.copy(color = colors.textSecondary))
            }
        }
    )
}
