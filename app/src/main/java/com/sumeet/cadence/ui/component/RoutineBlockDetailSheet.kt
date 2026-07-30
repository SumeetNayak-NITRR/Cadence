package com.sumeet.cadence.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.sumeet.cadence.data.model.RoutineBlock
import com.sumeet.cadence.data.model.Task
import com.sumeet.cadence.ui.theme.LocalAppColors
import com.sumeet.cadence.ui.theme.LocalAppTypography
import com.sumeet.cadence.ui.theme.Radius
import com.sumeet.cadence.ui.theme.Spacing
import com.sumeet.cadence.ui.component.categoryColor
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun RoutineBlockDetailSheet(
    block: RoutineBlock,
    attendancePercent: Float?,
    tasks: List<Task>,
    onSaveLocation: (String) -> Unit,
    onSaveDescription: (String) -> Unit,
    onAddTask: (String) -> Unit,
    onMarkPresent: () -> Unit,
    onMarkAbsent: () -> Unit,
    onMarkHoliday: () -> Unit,
    onTaskToggle: (Task) -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val accentColor = categoryColor(block.category)

    var locationText by remember { mutableStateOf(block.location ?: "") }
    var descriptionText by remember { mutableStateOf(block.description ?: "") }
    var newTaskText by remember { mutableStateOf("") }
    
    // Duration calc
    val start = try { LocalTime.parse(block.startTime.take(5), DateTimeFormatter.ofPattern("HH:mm")) } catch (e: Exception) { LocalTime.MIN }
    val end = try { LocalTime.parse(block.endTime.take(5), DateTimeFormatter.ofPattern("HH:mm")) } catch (e: Exception) { LocalTime.MIN }
    val durationMins = java.time.Duration.between(start, end).toMinutes()

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 32.dp),
        contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.md)
    ) {
        // ── Header ────────────────────────────────────────────────────────
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    CategoryDot(category = block.category, size = 16.dp)
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = block.label,
                        style = typo.displayMedium.copy(color = colors.textPrimary)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${block.startTime} — ${block.endTime} • $durationMins mins",
                        style = typo.bodyMedium.copy(color = colors.textSecondary)
                    )
                }
            }
            Spacer(Modifier.height(Spacing.xl))
        }

        // ── Action Buttons ────────────────────────────────────────────────
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = onMarkHoliday,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surface),
                    shape = RoundedCornerShape(Radius.md),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelled", style = typo.labelMedium.copy(color = colors.textSecondary))
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onMarkAbsent,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surface),
                    shape = RoundedCornerShape(Radius.md),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Absent", style = typo.labelMedium.copy(color = colors.textSecondary))
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onMarkPresent,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(Radius.md),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Present", style = typo.labelMedium.copy(color = colors.onPrimary))
                }
            }
            Spacer(Modifier.height(Spacing.xl))
        }

        // ── Live Attendance ───────────────────────────────────────────────
        if (attendancePercent != null) {
            item {
                val isWarning = attendancePercent < 75f
                val progressColor = if (isWarning) colors.danger else colors.primary

                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Analytics, contentDescription = null, tint = progressColor, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Current Attendance", style = typo.bodyMedium.copy(color = colors.textSecondary))
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(Radius.full))
                                    .background(colors.background)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction = attendancePercent / 100f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(Radius.full))
                                        .background(progressColor)
                                )
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Text("${attendancePercent.roundToInt()}%", style = typo.headingMedium.copy(color = progressColor))
                    }
                }
                Spacer(Modifier.height(Spacing.xl))
            }
        }

        // ── Location & Notes ──────────────────────────────────────────────
        item {
            EyebrowSection("Location & Details")
            Spacer(Modifier.height(Spacing.md))
            
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        BasicTextField(
                            value = locationText,
                            onValueChange = { locationText = it },
                            textStyle = typo.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.primary),
                            decorationBox = { innerTextField ->
                                if (locationText.isEmpty()) Text("Add classroom or location...", style = typo.bodyMedium.copy(color = colors.textMuted))
                                innerTextField()
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onSaveLocation(locationText) }),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    
                    HorizontalDivider(color = colors.outline, thickness = 0.5.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Notes, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        BasicTextField(
                            value = descriptionText,
                            onValueChange = { descriptionText = it },
                            textStyle = typo.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.primary),
                            decorationBox = { innerTextField ->
                                if (descriptionText.isEmpty()) Text("Add static notes (syllabus, links)...", style = typo.bodyMedium.copy(color = colors.textMuted))
                                innerTextField()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 60.dp)
                        )
                    }
                }
            }
            
            // Save Notes button if changed
            if (descriptionText != (block.description ?: "") || locationText != (block.location ?: "")) {
                Spacer(Modifier.height(Spacing.sm))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { 
                        onSaveLocation(locationText)
                        onSaveDescription(descriptionText)
                    }) {
                        Text("Save Details", style = typo.labelMedium.copy(color = colors.primary))
                    }
                }
            }
            Spacer(Modifier.height(Spacing.xl))
        }

        // ── Assignments & Labs ───────────────────────────────────────────
        item {
            EyebrowSection("Assignments & Lab Work")
            Spacer(Modifier.height(Spacing.md))
        }

        if (tasks.isEmpty()) {
            item {
                Text(
                    "No pending assignments for this class.",
                    style = typo.bodyMedium.copy(color = colors.textMuted),
                    modifier = Modifier.padding(bottom = Spacing.md)
                )
            }
        } else {
            items(tasks) { task ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(Radius.md))
                        .clickable { onTaskToggle(task) }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (task.done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (task.done) colors.success else colors.textMuted,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = task.text,
                        style = typo.bodyMedium.copy(
                            color = if (task.done) colors.textMuted else colors.textPrimary,
                            textDecoration = if (task.done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item { Spacer(Modifier.height(Spacing.md)) }
        }

        item {
            // Quick Add Task
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.full))
                    .background(colors.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                BasicTextField(
                    value = newTaskText,
                    onValueChange = { newTaskText = it },
                    textStyle = typo.bodyMedium.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.primary),
                    decorationBox = { innerTextField ->
                        if (newTaskText.isEmpty()) Text("Add a new assignment...", style = typo.bodyMedium.copy(color = colors.textMuted))
                        innerTextField()
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { 
                        if (newTaskText.isNotBlank()) {
                            onAddTask(newTaskText)
                            newTaskText = ""
                        }
                    }),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
