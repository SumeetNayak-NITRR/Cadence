package com.sumeet.cadence.ui.screen

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.sumeet.cadence.data.model.Task
import com.sumeet.cadence.ui.component.*
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.viewmodel.TaskFilter


import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions

@Composable
fun TaskFilterRow(
    currentFilter: TaskFilter,
    onFilterSelect: (TaskFilter) -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Spacing.screen),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val filters = listOf(
            TaskFilter.ALL to "All",
            TaskFilter.TODAY to "Today",
            TaskFilter.UPCOMING to "Upcoming",
            TaskFilter.INBOX to "Inbox"
        )
        
        items(filters) { (filter, label) ->
            val isSelected = currentFilter == filter
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.full))
                    .background(if (isSelected) colors.primary else colors.surface)
                    .clickable { onFilterSelect(filter) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = label,
                    style = typo.labelMedium.copy(
                        color = if (isSelected) colors.onPrimary else colors.textSecondary
                    )
                )
            }
        }
    }
}

@Composable
fun AddTaskBottomSheet(
    onAdd: (String, Int, String?) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    var text by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(0) }
    var dueDate by remember { mutableStateOf<String?>(null) }

    val calendar = java.util.Calendar.getInstance()
    val datePickerDialog = android.app.DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val m = (month + 1).toString().padStart(2, '0')
            val d = dayOfMonth.toString().padStart(2, '0')
            dueDate = "$year-$m-$d"
        },
        calendar.get(java.util.Calendar.YEAR),
        calendar.get(java.util.Calendar.MONTH),
        calendar.get(java.util.Calendar.DAY_OF_MONTH)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 48.dp, top = 8.dp)
    ) {
        androidx.compose.foundation.text.BasicTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            textStyle = typo.headingMedium.copy(color = colors.textPrimary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (text.isNotBlank()) onAdd(text, priority, dueDate)
                }
            ),
            decorationBox = { innerTextField ->
                if (text.isEmpty()) {
                    Text("e.g., Read documentation for 30 minutes", style = typo.headingMedium.copy(color = colors.textMuted))
                }
                innerTextField()
            }
        )
        
        Spacer(Modifier.height(24.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Priority Selector
                val pColor = when(priority) {
                    2 -> Color(0xFFFF5252)
                    1 -> Color(0xFFFFCA28)
                    else -> colors.textMuted
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(pColor.copy(alpha = 0.1f))
                        .clickable { priority = (priority + 1) % 3 }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Flag, contentDescription = "Priority", tint = pColor, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "P${3 - priority}", 
                        style = typo.labelMedium.copy(color = pColor)
                    )
                }

                // Date Selector
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (dueDate != null) colors.primary.copy(alpha = 0.1f) else colors.surfaceHigh)
                        .clickable { datePickerDialog.show() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.CalendarMonth, 
                        contentDescription = "Due Date", 
                        tint = if (dueDate != null) colors.primary else colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    if (dueDate != null) {
                        Spacer(Modifier.width(6.dp))
                        Text(dueDate!!, style = typo.labelMedium.copy(color = colors.primary))
                    }
                }
            }

            IconButton(
                onClick = { if (text.isNotBlank()) onAdd(text, priority, dueDate) },
                modifier = Modifier
                    .size(40.dp)
                    .background(if (text.isNotBlank()) colors.primary else colors.surfaceHigh, CircleShape)
            ) {
                Icon(Icons.Outlined.ArrowUpward, contentDescription = "Add", tint = if (text.isNotBlank()) colors.onPrimary else colors.textMuted)
            }
        }
    }
}

// Kanban features removed based on user feedback

@Composable
fun TaskListView(
    tasks: List<Task>,
    onToggleDone: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    LazyColumn(
        contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, bottom = 120.dp),
        verticalArrangement = Arrangement.Top
    ) {
        items(tasks.size) { index ->
            val task = tasks[index]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleDone(task.id) }
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Custom check circle (Todoist style)
                val checkColor = when {
                    task.done -> colors.textMuted
                    task.priority == 2 -> Color(0xFFFF5252)
                    task.priority == 1 -> Color(0xFFFFCA28)
                    else -> colors.textSecondary
                }
                
                Icon(
                    imageVector = if (task.done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = "Done",
                    tint = checkColor,
                    modifier = Modifier.size(24.dp)
                )
                
                Spacer(Modifier.width(16.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.text,
                        style = typo.bodyMedium.copy(
                            color = if (task.done) colors.textSecondary else colors.textPrimary,
                            textDecoration = if (task.done) TextDecoration.LineThrough else null
                        )
                    )
                    
                    if (task.dueDate != null || task.linkedGoalId != null) {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (task.dueDate != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Event, contentDescription = null, modifier = Modifier.size(12.dp), tint = if (task.done) colors.textMuted else colors.primary)
                                    Spacer(Modifier.width(4.dp))
                                    Text(task.dueDate, style = typo.caption.copy(color = if (task.done) colors.textMuted else colors.primary))
                                }
                            }
                            if (task.linkedGoalId != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(12.dp), tint = colors.textMuted)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Goal", style = typo.caption.copy(color = colors.textMuted))
                                }
                            }
                        }
                    }
                }
            }
            if (index < tasks.size - 1) {
                HorizontalDivider(color = colors.outline.copy(alpha = 0.5f), thickness = 0.5.dp)
            }
        }
    }
}
