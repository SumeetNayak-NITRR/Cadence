package com.sumeet.cadence.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumeet.cadence.data.model.Goal
import com.sumeet.cadence.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogProgressBottomSheet(
    goal: Goal,
    onDismiss: () -> Unit,
    onLog: (amount: Double) -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val valueType = goal.valueType ?: "time"
    val remaining = ((goal.targetValue ?: 100.0) - (goal.currentValue ?: 0.0)).coerceAtLeast(0.0)
    val progress = if ((goal.targetValue ?: 0.0) > 0)
        ((goal.currentValue ?: 0.0) / (goal.targetValue ?: 1.0)).coerceIn(0.0, 1.0).toFloat()
    else 0f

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Log Progress", style = typo.headingMedium.copy(color = colors.textPrimary))
                Text(goal.label, style = typo.bodyMedium.copy(color = colors.textSecondary), maxLines = 1)
            }

            // Current progress bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Progress", style = typo.caption.copy(color = colors.textMuted))
                    Text(
                        text = formatValue(goal.currentValue ?: 0.0, goal.targetValue ?: 100.0, valueType, goal.unit),
                        style = typo.monoNumbers.copy(color = colors.textSecondary)
                    )
                }
                Box(
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                        .clip(RoundedCornerShape(Radius.full))
                        .background(colors.outline.copy(alpha = 0.2f))
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(progress).height(8.dp)
                            .clip(RoundedCornerShape(Radius.full))
                            .background(colors.primary)
                    )
                }
            }

            HorizontalDivider(color = colors.outline.copy(alpha = 0.15f))

            // Logging UI based on type
            when (valueType) {
                "time"       -> TimeLogger(remaining = remaining, onLog = { onLog(it); onDismiss() })
                "count"      -> CountLogger(goal = goal, remaining = remaining, onLog = { onLog(it); onDismiss() })
                "completion" -> CompletionLogger(isDone = progress >= 1f, onLog = { onLog(if (it) 100.0 else 0.0); onDismiss() })
                else         -> TimeLogger(remaining = remaining, onLog = { onLog(it); onDismiss() })
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Time Logger — quick buttons + custom input
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun TimeLogger(remaining: Double, onLog: (Double) -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    var customMinStr by remember { mutableStateOf("") }
    val quickOptions = listOf(15, 25, 30, 45, 60, 90)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("QUICK LOG", style = typo.eyebrow.copy(color = colors.textMuted))

        // Quick buttons 2×3 grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            quickOptions.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { mins ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.primary.copy(alpha = 0.1f))
                                .border(1.dp, colors.primary.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .clickable { onLog(mins / 60.0) }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (mins >= 60) "${mins / 60}h" else "${mins}m",
                                    style = typo.headingMedium.copy(color = colors.primary, fontWeight = FontWeight.Bold)
                                )
                                if (mins >= 60 && mins % 60 != 0) {
                                    Text("${mins % 60}m", style = typo.caption.copy(color = colors.textSecondary))
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.15f))

        // Custom input
        Text("CUSTOM", style = typo.eyebrow.copy(color = colors.textMuted))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = customMinStr,
                onValueChange = { customMinStr = it },
                placeholder = { Text("e.g. 75", style = typo.bodyMedium.copy(color = colors.textMuted)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                    Text("min", style = typo.caption.copy(color = colors.textSecondary), modifier = Modifier.padding(end = 8.dp))
                }
            )
            Button(
                onClick = {
                    val min = customMinStr.toIntOrNull() ?: 0
                    if (min > 0) onLog(min / 60.0)
                },
                enabled = customMinStr.toIntOrNull()?.let { it > 0 } == true,
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                shape = RoundedCornerShape(Radius.md)
            ) {
                Text("Log", style = typo.labelLarge.copy(color = colors.surface))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Count Logger — stepper + custom
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CountLogger(goal: Goal, remaining: Double, onLog: (Double) -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    var count by remember { mutableStateOf(1) }
    val unit = goal.unit ?: "×"

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("HOW MANY?", style = typo.eyebrow.copy(color = colors.textMuted))

        // Stepper
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { if (count > 1) count-- },
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(colors.surface)
            ) {
                Text("−", style = typo.headingLarge.copy(color = if (count > 1) colors.primary else colors.textMuted))
            }
            Spacer(Modifier.width(24.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    count.toString(),
                    style = typo.displayLarge.copy(color = colors.textPrimary, letterSpacing = (-1).sp)
                )
                Text(unit, style = typo.caption.copy(color = colors.textSecondary))
            }
            Spacer(Modifier.width(24.dp))
            IconButton(
                onClick = { count++ },
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(colors.primary.copy(alpha = 0.12f))
            ) {
                Text("+", style = typo.headingLarge.copy(color = colors.primary))
            }
        }

        // Quick amounts
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 25, 50).forEach { q ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface)
                        .clickable { count = q }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("+$q", style = typo.labelMedium.copy(color = colors.textSecondary))
                }
            }
        }

        Button(
            onClick = { onLog(count.toDouble()) },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
            shape = RoundedCornerShape(Radius.md)
        ) {
            Text("Log $count $unit", style = typo.labelLarge.copy(color = colors.surface, fontWeight = FontWeight.Bold))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Completion Logger — single toggle
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CompletionLogger(isDone: Boolean, onLog: (Boolean) -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    ) {
        Text(
            text = if (isDone) "✅ This goal is complete!" else "Mark this goal as done?",
            style = typo.headingMedium.copy(color = colors.textPrimary),
            textAlign = TextAlign.Center
        )

        if (!isDone) {
            Button(
                onClick = { onLog(true) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                shape = RoundedCornerShape(Radius.md)
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Mark Complete", style = typo.labelLarge.copy(color = Color.White, fontWeight = FontWeight.Bold))
            }
        } else {
            OutlinedButton(
                onClick = { onLog(false) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(Radius.md),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.danger)
            ) {
                Text("Unmark Complete", style = typo.labelLarge.copy(color = colors.danger))
            }
        }
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

private fun formatValue(current: Double, target: Double, valueType: String, unit: String?): String {
    return when (valueType) {
        "time" -> {
            val curH = current.toInt()
            val curM = ((current - curH) * 60).toInt()
            val tgtH = target.toInt()
            val curStr = if (curM > 0) "${curH}h ${curM}m" else "${curH}h"
            "$curStr / ${tgtH}h"
        }
        "count" -> "${current.toInt()} / ${target.toInt()} ${unit ?: "×"}"
        "completion" -> if (current >= target) "Done" else "Not done"
        else -> "${current.toInt()} / ${target.toInt()}"
    }
}
