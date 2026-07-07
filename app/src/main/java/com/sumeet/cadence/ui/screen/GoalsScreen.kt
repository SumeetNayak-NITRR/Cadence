package com.sumeet.cadence.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    viewModel: GoalsViewModel = hiltViewModel()
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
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
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = Spacing.screen),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xl)
                ) {
                    items(uiState.northStars, key = { it.goal.id }) { nsNode ->
                        NorthStarTree(
                            node = nsNode,
                            onIncrement = { viewModel.incrementProgress(it) }
                        )
                    }
                    item { Spacer(Modifier.height(80.dp)) } // FAB padding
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
private fun NorthStarTree(node: NorthStarNode, onIncrement: (Goal) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        NorthStarCard(goal = node.goal, onIncrement = { onIncrement(node.goal) })
        
        Spacer(Modifier.height(Spacing.md))
        
        node.outcomes.forEach { outcomeNode ->
            Row(modifier = Modifier.fillMaxWidth()) {
                // Tree connector line
                Box(
                    modifier = Modifier
                        .padding(start = 24.dp, end = 16.dp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(LocalAppColors.current.outline.copy(alpha = 0.5f))
                )
                
                Column(modifier = Modifier.weight(1f)) {
                    OutcomeCard(goal = outcomeNode.goal, onIncrement = { onIncrement(outcomeNode.goal) })
                    
                    Spacer(Modifier.height(Spacing.sm))
                    
                    outcomeNode.focuses.forEach { focusNode ->
                        FocusCard(goal = focusNode.goal, onIncrement = { onIncrement(focusNode.goal) })
                        Spacer(Modifier.height(Spacing.xs))
                    }
                    Spacer(Modifier.height(Spacing.sm))
                }
            }
        }
    }
}

@Composable
private fun NorthStarCard(goal: Goal, onIncrement: () -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val progress = calculateProgress(goal)
    val isDone = progress >= 1f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.lg))
            .background(colors.surfaceHigh)
            .border(1.dp, colors.primary.copy(alpha = 0.5f), RoundedCornerShape(Radius.lg))
            .padding(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Star, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("NORTH STAR", style = typo.eyebrow.copy(color = colors.primary))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = goal.label,
                style = typo.headingMedium.copy(color = colors.textPrimary)
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AppProgressBar(progress = progress, color = if (isDone) colors.success else colors.primary, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(16.dp))
                if (!isDone) {
                    Text(
                        text = "+",
                        style = typo.bodyLarge.copy(color = colors.primary, fontWeight = FontWeight.Bold),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.1f))
                            .clickable { onIncrement() }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                } else {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = colors.success, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

@Composable
private fun OutcomeCard(goal: Goal, onIncrement: () -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val progress = calculateProgress(goal)

    AppCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("OUTCOME", style = typo.caption.copy(color = colors.textMuted))
                Text(goal.label, style = typo.bodyLarge.copy(color = colors.textPrimary, fontWeight = FontWeight.SemiBold))
            }
            Text("${(progress * 100).toInt()}%", style = typo.monoNumbers.copy(color = colors.textSecondary))
        }
        Spacer(Modifier.height(8.dp))
        AppProgressBar(progress = progress, color = colors.primary, modifier = Modifier.padding(horizontal = 12.dp))
        Spacer(Modifier.height(8.dp))
        if (progress < 1f) {
            Text(
                text = "+ Update",
                style = typo.labelMedium.copy(color = colors.primary),
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clickable { onIncrement() }
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun FocusCard(goal: Goal, onIncrement: () -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val progress = calculateProgress(goal)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .background(colors.surface)
            .clickable { onIncrement() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Flag, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(goal.label, style = typo.bodyMedium.copy(color = colors.textPrimary), modifier = Modifier.weight(1f))
        Text("${(progress * 100).toInt()}%", style = typo.caption.copy(color = colors.textMuted))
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
