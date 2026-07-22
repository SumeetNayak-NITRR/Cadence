package com.sumeet.cadence.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumeet.cadence.data.model.Goal
import com.sumeet.cadence.ui.theme.*

// ─── Category constants ────────────────────────────────────────────────────
private val CATEGORIES = listOf("Work", "Study", "Exercise", "Reading", "Finance", "Health", "Personal")
private val CATEGORY_COLORS = mapOf(
    "Work"     to Color(0xFF5C9DEB),
    "Study"    to Color(0xFF9B7FE8),
    "Exercise" to Color(0xFFFF8C42),
    "Reading"  to Color(0xFF4CAF8A),
    "Finance"  to Color(0xFFFFD54F),
    "Health"   to Color(0xFFEF5350),
    "Personal" to Color(0xFFAB47BC)
)

// ─── Goal type metadata ────────────────────────────────────────────────────
private data class GoalTypeInfo(
    val type: String,       // internal: northstar, outcome, focus
    val label: String,
    val emoji: String,
    val description: String,
    val icon: ImageVector
)

private val GOAL_TYPES = listOf(
    GoalTypeInfo("northstar", "Big Goal", "🎯",
        "The big thing you want to achieve. E.g. \"Become a senior developer\"",
        Icons.Outlined.EmojiEvents),
    GoalTypeInfo("outcome", "Milestone", "🏁",
        "A major checkpoint on the way to your Big Goal. E.g. \"Complete Compose course\"",
        Icons.Outlined.Flag),
    GoalTypeInfo("focus", "Daily Habit", "🔁",
        "What you do regularly to get there. E.g. \"Study 1 hour every day\"",
        Icons.Outlined.Repeat)
)

// ─── Value type ────────────────────────────────────────────────────────────
private data class ValueTypeInfo(val id: String, val label: String, val hint: String, val icon: ImageVector)
private val VALUE_TYPES = listOf(
    ValueTypeInfo("time",       "Time",       "Target hours (e.g. 100)", Icons.Outlined.Timer),
    ValueTypeInfo("count",      "Count",      "Target count (e.g. 30)", Icons.Outlined.Repeat),
    ValueTypeInfo("completion", "Completion", "Done / Not done",         Icons.Outlined.CheckCircle)
)

// ─────────────────────────────────────────────────────────────────────────────
// AddGoalBottomSheet
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddGoalBottomSheet(
    rawGoals: List<Goal>,
    initialType: String? = null,
    initialParentId: String? = null,
    onDismiss: () -> Unit,
    onAdd: (
        title: String,
        type: String,
        parentId: String?,
        target: Double,
        category: String?,
        startDate: String?,
        targetDate: String?,
        valueType: String,
        unit: String?
    ) -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Form state
    var title       by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(initialType ?: "northstar") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedParentId by remember { mutableStateOf<String?>(initialParentId) }
    var targetStr   by remember { mutableStateOf("") }
    var targetDate  by remember { mutableStateOf("") }
    var selectedValueType by remember { mutableStateOf("time") }
    var customUnit  by remember { mutableStateOf("") }

    val possibleParents = when (selectedType) {
        "outcome" -> rawGoals.filter { it.type == "northstar" }
        "focus"   -> rawGoals.filter { it.type == "outcome" }
        else      -> emptyList()
    }

    val canCreate = title.isNotBlank() &&
            (selectedType == "northstar" || selectedParentId != null) &&
            (selectedValueType == "completion" || targetStr.toDoubleOrNull() != null)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceHigh,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .width(40.dp).height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.outline.copy(alpha = 0.4f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // ── Header ──────────────────────────────────────────────────────
            Text("New Goal", style = typo.headingMedium.copy(color = colors.textPrimary))

            // ── Step 1: What kind? ──────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("WHAT KIND?", style = typo.eyebrow.copy(color = colors.textMuted))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GOAL_TYPES.forEach { typeInfo ->
                        val isSelected = selectedType == typeInfo.type
                        GoalTypeCard(
                            info = typeInfo,
                            isSelected = isSelected,
                            onClick = {
                                selectedType = typeInfo.type
                                selectedParentId = null
                            }
                        )
                    }
                }
            }

            // ── Step 2: Name ─────────────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("GOAL TITLE", style = typo.eyebrow.copy(color = colors.textMuted))
                val typeLabel = GOAL_TYPES.find { it.type == selectedType }?.label ?: "Goal"
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("What's your $typeLabel?", style = typo.bodyMedium.copy(color = colors.textMuted)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.outline.copy(alpha = 0.4f),
                        cursorColor = colors.primary
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Radius.md)
                )
            }

            // ── Step 3: Category ─────────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CATEGORY", style = typo.eyebrow.copy(color = colors.textMuted))
                // Wrap chips
                val chunks = CATEGORIES.chunked(4)
                chunks.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { cat ->
                            val isSelected = selectedCategory == cat
                            val chipColor = CATEGORY_COLORS[cat] ?: colors.primary
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(Radius.full))
                                    .background(if (isSelected) chipColor else chipColor.copy(alpha = 0.12f))
                                    .border(1.dp, if (isSelected) chipColor else chipColor.copy(alpha = 0.3f), RoundedCornerShape(Radius.full))
                                    .clickable { selectedCategory = if (isSelected) null else cat }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    cat,
                                    style = typo.labelMedium.copy(
                                        color = if (isSelected) Color.White else chipColor,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // ── Step 4: Tracking type ─────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("TRACK PROGRESS BY", style = typo.eyebrow.copy(color = colors.textMuted))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VALUE_TYPES.forEach { vt ->
                        val isSelected = selectedValueType == vt.id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) colors.primary else colors.surface)
                                .border(1.dp, if (isSelected) colors.primary else colors.outline.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .clickable { selectedValueType = vt.id }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(vt.icon, contentDescription = null,
                                    tint = if (isSelected) colors.surface else colors.textSecondary,
                                    modifier = Modifier.size(18.dp))
                                Text(vt.label,
                                    style = typo.caption.copy(
                                        color = if (isSelected) colors.surface else colors.textSecondary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ))
                            }
                        }
                    }
                }
            }

            // ── Step 5: Target value (conditional) ───────────────────────────
            AnimatedVisibility(
                visible = selectedValueType != "completion",
                enter = expandVertically(tween(200)),
                exit = shrinkVertically(tween(200))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val hint = VALUE_TYPES.find { it.id == selectedValueType }?.hint ?: "Target"
                    Text("TARGET", style = typo.eyebrow.copy(color = colors.textMuted))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = targetStr,
                            onValueChange = { targetStr = it },
                            placeholder = { Text(hint, style = typo.bodyMedium.copy(color = colors.textMuted)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = colors.outline.copy(alpha = 0.4f),
                                cursorColor = colors.primary
                            ),
                            shape = RoundedCornerShape(Radius.md),
                            trailingIcon = {
                                Text(
                                    text = if (selectedValueType == "time") "hrs" else customUnit.ifBlank { "×" },
                                    style = typo.caption.copy(color = colors.textSecondary),
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                        )
                        if (selectedValueType == "count") {
                            OutlinedTextField(
                                value = customUnit,
                                onValueChange = { customUnit = it },
                                placeholder = { Text("Unit (e.g. pages)", style = typo.bodyMedium.copy(color = colors.textMuted)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary,
                                    focusedBorderColor = colors.primary,
                                    unfocusedBorderColor = colors.outline.copy(alpha = 0.4f),
                                    cursorColor = colors.primary
                                ),
                                shape = RoundedCornerShape(Radius.md)
                            )
                        }
                    }
                }
            }

            // ── Step 6: Deadline ──────────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("DEADLINE (OPTIONAL)", style = typo.eyebrow.copy(color = colors.textMuted))
                OutlinedTextField(
                    value = targetDate,
                    onValueChange = { targetDate = it },
                    placeholder = { Text("YYYY-MM-DD", style = typo.bodyMedium.copy(color = colors.textMuted)) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.outline.copy(alpha = 0.4f),
                        cursorColor = colors.primary
                    ),
                    shape = RoundedCornerShape(Radius.md)
                )
            }

            // ── Step 7: Parent (if not Big Goal) ─────────────────────────────
            AnimatedVisibility(
                visible = selectedType != "northstar",
                enter = expandVertically(tween(200)),
                exit = shrinkVertically(tween(200))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val parentLabel = if (selectedType == "outcome") "LINK TO BIG GOAL" else "LINK TO MILESTONE"
                    Text(parentLabel, style = typo.eyebrow.copy(color = colors.textMuted))
                    if (possibleParents.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.danger.copy(alpha = 0.08f))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Warning, contentDescription = null, tint = colors.danger, modifier = Modifier.size(16.dp))
                            Text(
                                if (selectedType == "outcome") "Create a Big Goal first, then add milestones."
                                else "Create a Milestone first, then add Daily Habits.",
                                style = typo.caption.copy(color = colors.danger)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            possibleParents.forEach { parent ->
                                val isSelected = selectedParentId == parent.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) colors.primary.copy(alpha = 0.12f) else colors.surface)
                                        .border(1.dp, if (isSelected) colors.primary else Color.Transparent, RoundedCornerShape(10.dp))
                                        .clickable { selectedParentId = parent.id }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedParentId = parent.id },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = colors.primary,
                                            unselectedColor = colors.textMuted
                                        )
                                    )
                                    Text(parent.label, style = typo.bodyMedium.copy(color = colors.textPrimary))
                                }
                            }
                        }
                    }
                }
            }

            // ── Create Button ─────────────────────────────────────────────────
            Button(
                onClick = {
                    val target = if (selectedValueType == "completion") 100.0
                               else targetStr.toDoubleOrNull() ?: 100.0
                    onAdd(
                        title, selectedType, selectedParentId,
                        target, selectedCategory, null,
                        targetDate.takeIf { it.isNotBlank() },
                        selectedValueType,
                        customUnit.takeIf { it.isNotBlank() }
                    )
                },
                enabled = canCreate,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(Radius.md),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, disabledContainerColor = colors.outline.copy(alpha = 0.3f))
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.surface)
                Spacer(Modifier.width(8.dp))
                Text("Create Goal", style = typo.labelLarge.copy(color = colors.surface, fontWeight = FontWeight.Bold))
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// GoalTypeCard
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun GoalTypeCard(info: GoalTypeInfo, isSelected: Boolean, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) colors.primary.copy(alpha = 0.1f) else colors.surface)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) colors.primary else colors.outline.copy(alpha = 0.2f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(info.emoji, fontSize = 24.sp)
        Column(modifier = Modifier.weight(1f)) {
            Text(info.label, style = typo.bodyLarge.copy(color = colors.textPrimary, fontWeight = FontWeight.SemiBold))
            Text(info.description, style = typo.caption.copy(color = colors.textSecondary), maxLines = 2)
        }
        if (isSelected) {
            Box(
                modifier = Modifier.size(20.dp).clip(CircleShape).background(colors.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.surface, modifier = Modifier.size(12.dp))
            }
        }
    }
}
