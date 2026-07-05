package com.sumeet.cadence.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.sumeet.cadence.data.model.RoutineBlock
import com.sumeet.cadence.data.model.Task
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.viewmodel.HomeViewModel
import com.sumeet.cadence.util.blockProgress
import com.sumeet.cadence.util.formatTime
import com.sumeet.cadence.util.minutesLeft
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import androidx.compose.ui.platform.LocalContext
import com.sumeet.cadence.util.PermissionHelper
import android.content.Intent
import com.sumeet.cadence.ui.component.PermissionsBanner

@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
    ) {
        item {
            LiveClock()
            Spacer(Modifier.height(20.dp))
        }

        item {
            val context = LocalContext.current
            var hasPermissions by remember { mutableStateOf(PermissionHelper.allCriticalPermissionsGranted(context)) }
            
            // Re-check permissions when the screen recomposes (e.g., coming back from settings)
            LaunchedEffect(Unit) {
                hasPermissions = PermissionHelper.allCriticalPermissionsGranted(context)
            }
            
            LaunchedEffect(hasPermissions) {
                if (hasPermissions) {
                    com.sumeet.cadence.service.RoutineMonitorService.start(context)
                }
            }

            if (!hasPermissions) {
                PermissionsBanner(
                    onGrantClicked = {
                        if (!PermissionHelper.hasUsageStatsPermission(context)) {
                            PermissionHelper.openUsageStatsSettings(context)
                        } else if (!PermissionHelper.hasOverlayPermission(context)) {
                            PermissionHelper.openOverlaySettings(context)
                        }
                    }
                )
                Spacer(Modifier.height(20.dp))
            }
        }

        item {
            SectionLabel("NOW")
            Spacer(Modifier.height(6.dp))
            CurrentBlockCard(
                block = uiState.currentBlock,
                onDone = { viewModel.markBlockDone(it) },
                onSkip = { viewModel.markBlockSkipped(it) }
            )
            Spacer(Modifier.height(20.dp))
        }

        if (uiState.upcomingBlocks.isNotEmpty()) {
            item {
                SectionLabel("UPCOMING")
                Spacer(Modifier.height(6.dp))
            }
            items(uiState.upcomingBlocks) { block ->
                UpcomingBlockRow(block)
                Spacer(Modifier.height(4.dp))
            }
            item { Spacer(Modifier.height(20.dp)) }
        }

        item {
            SectionLabel("TASKS")
            Spacer(Modifier.height(6.dp))
        }
        items(uiState.tasks) { task ->
            TaskRow(task = task, onToggle = { viewModel.toggleTask(task.id) })
            Spacer(Modifier.height(4.dp))
        }
        item {
            AddTaskRow(onAdd = { viewModel.addTask(it) })
            Spacer(Modifier.height(24.dp))
        }

        item {
            DayProgressBar(done = uiState.tasksDone, total = uiState.tasksTotal)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun LiveClock() {
    var timeText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            timeText = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            kotlinx.coroutines.delay(1000)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = timeText,
            style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 32.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
        )
        Text(
            text = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM")),
            style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = TextSecondary)
        )
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text,
        style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, letterSpacing = 0.22.em, color = TextSecondary)
    )
}

@Composable
fun CurrentBlockCard(
    block: RoutineBlock?,
    onDone: (RoutineBlock) -> Unit,
    onSkip: (RoutineBlock) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Raised)
            .border(1.dp, Border, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        if (block == null) {
            Text(
                text = "No active block right now",
                style = TextStyle(fontFamily = InterFamily, fontSize = 14.sp, color = TextSecondary)
            )
        } else {
            val color = categoryColor(block.category)
            val progress by animateFloatAsState(
                targetValue = blockProgress(block.startTime, block.endTime),
                animationSpec = tween(600), label = "progress"
            )
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = block.category.uppercase(),
                            style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, letterSpacing = 0.15.em, color = color)
                        )
                    }
                    Text(
                        text = minutesLeft(block.endTime),
                        style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = TextSecondary)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = block.label,
                    style = TextStyle(fontFamily = InterFamily, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${formatTime(block.startTime)} – ${formatTime(block.endTime)}",
                    style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = TextSecondary)
                )
                Spacer(Modifier.height(12.dp))
                // Progress bar
                Box(
                    modifier = Modifier.fillMaxWidth().height(3.dp)
                        .clip(RoundedCornerShape(2.dp)).background(Border)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(progress).fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp)).background(color)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onDone(block) },
                        colors = ButtonDefaults.buttonColors(containerColor = color.copy(alpha = 0.15f), contentColor = color),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Done", style = TextStyle(fontFamily = InterFamily, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                    }
                    TextButton(
                        onClick = { onSkip(block) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Skip", style = TextStyle(fontFamily = InterFamily, fontSize = 12.sp, color = TextSecondary))
                    }
                }
            }
        }
    }
}

@Composable
fun UpcomingBlockRow(block: RoutineBlock) {
    val color = categoryColor(block.category)
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Surface)
            .border(1.dp, Border, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.width(2.dp).height(24.dp).clip(RoundedCornerShape(1.dp)).background(color))
            Spacer(Modifier.width(10.dp))
            Text(block.label, style = TextStyle(fontFamily = InterFamily, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary))
        }
        Text(formatTime(block.startTime), style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = TextSecondary))
    }
}

@Composable
fun TaskRow(task: Task, onToggle: () -> Unit) {
    val textColor by animateColorAsState(
        targetValue = if (task.done) TextSecondary else TextPrimary, label = "taskColor"
    )
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onToggle() }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(18.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (task.done) Accent else Color.Transparent)
                .border(1.5.dp, if (task.done) Accent else TextSecondary, RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (task.done) {
                Text("✓", style = TextStyle(fontSize = 10.sp, color = Background, fontWeight = FontWeight.Bold))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(task.text, style = TextStyle(fontFamily = InterFamily, fontSize = 14.sp, color = textColor), modifier = Modifier.weight(1f))
    }
}

@Composable
fun AddTaskRow(onAdd: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("+", style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 14.sp, color = TextSecondary), modifier = Modifier.padding(end = 10.dp))
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.weight(1f),
            textStyle = TextStyle(fontFamily = InterFamily, fontSize = 14.sp, color = TextPrimary),
            cursorBrush = SolidColor(Accent),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                if (text.isNotBlank()) { onAdd(text.trim()); text = "" }
            }),
            decorationBox = { inner ->
                if (text.isEmpty()) Text("Add a task…", style = TextStyle(fontFamily = InterFamily, fontSize = 14.sp, color = TextFaint))
                inner()
            }
        )
    }
}

@Composable
fun DayProgressBar(done: Int, total: Int) {
    val progress = if (total == 0) 0f else done.toFloat() / total
    val anim by animateFloatAsState(targetValue = progress, animationSpec = tween(800), label = "dayProg")
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TODAY", style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, letterSpacing = 0.2.em, color = TextSecondary))
            Text("$done / $total tasks", style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = TextSecondary))
        }
        Spacer(Modifier.height(6.dp))
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp)).background(Border)) {
            Box(modifier = Modifier.fillMaxWidth(anim).fillMaxHeight().clip(RoundedCornerShape(1.dp)).background(Green))
        }
    }
}
