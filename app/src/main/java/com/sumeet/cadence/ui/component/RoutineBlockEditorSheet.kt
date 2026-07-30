package com.sumeet.cadence.ui.component

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sumeet.cadence.data.model.RoutineBlock
import com.sumeet.cadence.ui.theme.*
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineBlockEditorSheet(
    categories: Set<String>,
    initialBlock: RoutineBlock?,
    onDismiss: () -> Unit,
    onSave: (RoutineBlock) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val context = LocalContext.current

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Form State
    var label by remember { mutableStateOf(initialBlock?.label ?: "") }
    var startTime by remember { mutableStateOf(initialBlock?.startTime ?: "08:00") }
    var endTime by remember { mutableStateOf(initialBlock?.endTime ?: "09:00") }
    var category by remember { mutableStateOf(initialBlock?.category ?: categories.firstOrNull() ?: "") }
    
    // Days logic (1=Mon, 7=Sun). Default to Mon-Fri (1..5)
    var activeDays by remember { mutableStateOf(initialBlock?.days?.toSet() ?: setOf(1, 2, 3, 4, 5)) }

    val daysOfWeek = listOf(
        1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S"
    )

    fun showTimePicker(initialTime: String, onTimeSelected: (String) -> Unit) {
        val parts = initialTime.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(
            context,
            { _, selectedHour, selectedMin ->
                onTimeSelected(String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMin))
            },
            hour, min, false
        ).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screen, vertical = Spacing.md)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = if (initialBlock != null) "Edit Block" else "New Block",
                style = typo.headingMedium.copy(color = colors.textPrimary)
            )
            Spacer(Modifier.height(Spacing.xl))

            // Label
            Text("WHAT", style = typo.eyebrow.copy(color = colors.textMuted))
            Spacer(Modifier.height(Spacing.xs))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.md))
                    .background(colors.background)
                    .padding(Spacing.md)
            ) {
                BasicTextField(
                    value = label,
                    onValueChange = { label = it },
                    textStyle = typo.bodyLarge.copy(color = colors.textPrimary),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { innerTextField ->
                        if (label.isEmpty()) {
                            Text("e.g. Morning Workout", style = typo.bodyLarge.copy(color = colors.textMuted))
                        }
                        innerTextField()
                    }
                )
            }
            Spacer(Modifier.height(Spacing.lg))

            // Time
            Text("WHEN", style = typo.eyebrow.copy(color = colors.textMuted))
            Spacer(Modifier.height(Spacing.xs))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                // Start Time
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(Radius.md))
                        .background(colors.background)
                        .clickable { showTimePicker(startTime) { startTime = it } }
                        .padding(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.AccessTime, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Spacing.sm))
                    Text(startTime, style = typo.bodyLarge.copy(color = colors.textPrimary))
                }
                
                // End Time
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(Radius.md))
                        .background(colors.background)
                        .clickable { showTimePicker(endTime) { endTime = it } }
                        .padding(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.AccessTime, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Spacing.sm))
                    Text(endTime, style = typo.bodyLarge.copy(color = colors.textPrimary))
                }
            }
            Spacer(Modifier.height(Spacing.lg))

            // Days
            Text("REPEAT", style = typo.eyebrow.copy(color = colors.textMuted))
            Spacer(Modifier.height(Spacing.xs))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                daysOfWeek.forEach { (dayInt, dayStr) ->
                    val isSelected = activeDays.contains(dayInt)
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) colors.primary else colors.background)
                            .clickable {
                                activeDays = if (isSelected) activeDays - dayInt else activeDays + dayInt
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dayStr,
                            style = typo.labelLarge.copy(color = if (isSelected) colors.onPrimary else colors.textSecondary)
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.lg))

            // Category
            Text("CATEGORY", style = typo.eyebrow.copy(color = colors.textMuted))
            Spacer(Modifier.height(Spacing.xs))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                items(categories.toList().sorted()) { cat ->
                    val isSelected = category == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radius.full))
                            .background(if (isSelected) categoryColor(cat) else colors.background)
                            .clickable { category = cat }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = cat.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() },
                            style = typo.labelMedium.copy(color = if (isSelected) Color.White else colors.textSecondary)
                        )
                    }
                }
            }
            
            Spacer(Modifier.height(Spacing.xxl))
            
            // Actions
            Row(modifier = Modifier.fillMaxWidth()) {
                if (initialBlock != null && onDelete != null) {
                    IconButton(
                        onClick = { onDelete(initialBlock.id) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radius.md))
                            .background(colors.danger.copy(alpha = 0.1f))
                            .size(56.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = colors.danger)
                    }
                    Spacer(Modifier.width(Spacing.md))
                }
                
                Button(
                    onClick = {
                        if (label.isNotBlank()) {
                            val newBlock = initialBlock?.copy(
                                label = label,
                                startTime = startTime,
                                endTime = endTime,
                                category = category,
                                days = activeDays.toList().sorted()
                            ) ?: RoutineBlock(
                                label = label,
                                startTime = startTime,
                                endTime = endTime,
                                category = category,
                                days = activeDays.toList().sorted(),
                                createdAt = java.time.Instant.now().toString()
                            )
                            onSave(newBlock)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                    shape = RoundedCornerShape(Radius.lg)
                ) {
                    Text(
                        text = "Save Block",
                        style = typo.labelLarge.copy(color = colors.onPrimary, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
