package com.sumeet.cadence.ui.screen

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.sumeet.cadence.data.model.RoutineBlock
import com.sumeet.cadence.data.model.Task
import com.sumeet.cadence.ui.component.PermissionsBanner
import com.sumeet.cadence.ui.component.cadenceSurface
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.viewmodel.HomeViewModel
import com.sumeet.cadence.util.PermissionHelper
import com.sumeet.cadence.util.blockProgress
import com.sumeet.cadence.util.formatTime
import com.sumeet.cadence.util.minutesLeft
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.min

// ─────────────────────────────────────────────────────────────────────────────
// HomeScreen
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Bottom Sheet State
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showJournalSheet by remember { mutableStateOf(false) }
    var blockToComplete by remember { mutableStateOf<RoutineBlock?>(null) }

    // Permissions check
    var hasPermissions by remember { mutableStateOf(PermissionHelper.allCriticalPermissionsGranted(context)) }
    LaunchedEffect(Unit) { hasPermissions = PermissionHelper.allCriticalPermissionsGranted(context) }
    LaunchedEffect(hasPermissions) {
        if (hasPermissions) com.sumeet.cadence.service.RoutineMonitorService.start(context)
    }

    // Load streak once
    LaunchedEffect(Unit) { viewModel.loadStreak() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ColBackground)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // ─ Header ─────────────────────────────────────────────────────
            item {
                HomeHeader(streak = uiState.streak, navController = navController)
            }

            // ─ Permissions banner ─────────────────────────────────────────
            if (!hasPermissions) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                        PermissionsBanner(
                            onGrantClicked = {
                                if (!PermissionHelper.hasUsageStatsPermission(context))
                                    PermissionHelper.openUsageStatsSettings(context)
                                else if (!PermissionHelper.hasOverlayPermission(context))
                                    PermissionHelper.openOverlaySettings(context)
                            }
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }

            // ─ Current Block Card ─────────────────────────────────────────
            item {
                CurrentBlockCard(
                    block = uiState.currentBlock,
                    isPomoRunning = viewModel.isPomoRunning.collectAsStateWithLifecycle().value,
                    pomoTimeLeft = viewModel.pomoTimeLeft.collectAsStateWithLifecycle().value,
                    onPomoStart = { viewModel.startPomodoro() },
                    onPomoPause = { viewModel.pausePomodoro() },
                    onDone = { 
                        blockToComplete = it
                        showJournalSheet = true 
                    },
                    onSkip = { viewModel.markBlockSkipped(it) }
                )
                Spacer(Modifier.height(32.dp))
            }

            // ─ Upcoming ───────────────────────────────────────────────────
            if (uiState.upcomingBlocks.isNotEmpty()) {
                item {
                    SectionLabel("Upcoming", modifier = Modifier.padding(horizontal = 24.dp))
                    Spacer(Modifier.height(16.dp))
                }
                items(uiState.upcomingBlocks) { block ->
                    UpcomingBlockRow(
                        block = block,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                    )
                }
                item { Spacer(Modifier.height(32.dp)) }
            }

            // ─ Tasks ──────────────────────────────────────────────────────
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("Tasks")
                    if (uiState.tasksTotal > 0) {
                        Text(
                            text = "${uiState.tasksDone}/${uiState.tasksTotal} done",
                            style = TextStyle(
                                fontFamily = InterFamily,
                                fontSize = 12.sp,
                                color = ColPrimaryAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            items(uiState.tasks) { task ->
                TaskRow(
                    task = task,
                    onToggle = { viewModel.toggleTask(task.id) },
                    onEdit = { newText -> viewModel.updateTask(task.id, newText) },
                    onDelete = { viewModel.deleteTask(task.id) },
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                )
            }
            item {
                AddTaskRow(
                    onAdd = { viewModel.addTask(it) },
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                )
                Spacer(Modifier.height(32.dp))
            }
        }
        
        // ─ Micro-Journal Bottom Sheet ─────────────────────────────────
        if (showJournalSheet && blockToComplete != null) {
            ModalBottomSheet(
                onDismissRequest = { showJournalSheet = false },
                sheetState = sheetState,
                containerColor = ColSurface
            ) {
                MicroJournalSheetContent(
                    block = blockToComplete!!,
                    onSave = { note, mood ->
                        viewModel.markBlockDone(blockToComplete!!)
                        // In a real app, we'd pass note/mood to ViewModel to save in ActivityLog
                        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (!sheetState.isVisible) showJournalSheet = false
                        }
                    },
                    onSkip = {
                        viewModel.markBlockDone(blockToComplete!!)
                        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (!sheetState.isVisible) showJournalSheet = false
                        }
                    }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Header
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun HomeHeader(streak: Int, navController: NavController) {
    var timeText by remember { mutableStateOf("") }
    var greeting by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            val now = LocalTime.now()
            timeText = now.format(DateTimeFormatter.ofPattern("HH:mm"))
            greeting = when (now.hour) {
                in 5..11  -> "Good Morning"
                in 12..17 -> "Good Afternoon"
                in 18..21 -> "Good Evening"
                else      -> "Late Night"
            }
            kotlinx.coroutines.delay(1_000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 52.dp, bottom = 32.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = greeting,
                    style = TextStyle(
                        fontFamily = InterFamily,
                        fontSize = 14.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = LocalDate.now()
                        .format(DateTimeFormatter.ofPattern("EEEE, d MMM")),
                    style = TextStyle(
                        fontFamily = InterFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Streak badge
                if (streak > 0) {
                    Row(
                        modifier = Modifier
                            .cadenceSurface(20.dp, 4.dp)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("🔥", fontSize = 14.sp)
                        Text(
                            text = "$streak",
                            style = TextStyle(
                                fontFamily = InterFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = ColSuccess
                            )
                        )
                    }
                }
                
                // Actions (Settings & Goals)
                TextButton(onClick = { navController.navigate("goals") }, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(40.dp)) {
                    Text("🎯", fontSize = 20.sp)
                }
                TextButton(onClick = { navController.navigate("settings") }, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(40.dp)) {
                    Text("⚙️", fontSize = 20.sp)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Current Block Card
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun CurrentBlockCard(
    block: RoutineBlock?,
    isPomoRunning: Boolean,
    pomoTimeLeft: Int,
    onPomoStart: () -> Unit,
    onPomoPause: () -> Unit,
    onDone: (RoutineBlock) -> Unit,
    onSkip: (RoutineBlock) -> Unit
) {
    val accentColor = block?.let { categoryColor(it.category, LocalCadenceColors.current.isDark) } ?: ColPrimaryAccent
    val progress by animateFloatAsState(
        targetValue = block?.let { blockProgress(it.startTime, it.endTime) } ?: 0f,
        animationSpec = tween(600), label = "progress"
    )

    Box(modifier = Modifier.padding(horizontal = 24.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .cadenceSurface(24.dp, 8.dp)
                .padding(24.dp)
        ) {
            if (block == null) {
                // Empty state
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        "No active block",
                        style = TextStyle(fontFamily = InterFamily, fontSize = 18.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Free time — enjoy it",
                        style = TextStyle(fontFamily = InterFamily, fontSize = 14.sp, color = TextSecondary)
                    )
                    Spacer(Modifier.height(24.dp))
                }
            } else {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = block.category.uppercase(),
                            style = TextStyle(
                                fontFamily = InterFamily,
                                fontSize = 11.sp,
                                letterSpacing = 0.1.em,
                                color = accentColor,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = minutesLeft(block.endTime),
                            style = TextStyle(
                                fontFamily = InterFamily,
                                fontSize = 13.sp,
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    Text(
                        text = block.label,
                        style = TextStyle(
                            fontFamily = InterFamily,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = "${formatTime(block.startTime)}  to  ${formatTime(block.endTime)}",
                        style = TextStyle(
                            fontFamily = InterFamily,
                            fontSize = 14.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    )

                    Spacer(Modifier.height(32.dp))

                    // Progress Track or Pomodoro
                    if (isPomoRunning || pomoTimeLeft < 25 * 60) {
                        // Show Pomodoro Timer
                        val mins = pomoTimeLeft / 60
                        val secs = pomoTimeLeft % 60
                        val pomoProgress = pomoTimeLeft.toFloat() / (25 * 60)
                        
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = String.format("%02d:%02d", mins, secs),
                                style = TextStyle(fontFamily = InterFamily, fontSize = 48.sp, fontWeight = FontWeight.Bold, color = accentColor)
                            )
                            Spacer(Modifier.height(16.dp))
                            Box(
                                modifier = Modifier.fillMaxWidth().height(8.dp).background(ColBackground.copy(alpha = 0.4f), CircleShape)
                            ) {
                                Box(modifier = Modifier.fillMaxWidth(pomoProgress).fillMaxHeight().background(accentColor, CircleShape))
                            }
                        }
                    } else {
                        // Standard Progress Track
                        Box(
                            modifier = Modifier.fillMaxWidth().height(8.dp).background(ColBackground.copy(alpha = 0.4f), CircleShape)
                        ) {
                            Box(modifier = Modifier.fillMaxWidth(progress).fillMaxHeight().background(accentColor, CircleShape))
                        }
                    }

                    Spacer(Modifier.height(32.dp))

                    // Buttons
                    if (isPomoRunning) {
                        Button(
                            onClick = onPomoPause,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ColWarning, contentColor = ColBackground)
                        ) {
                            Text("Pause Focus", style = TextStyle(fontFamily = InterFamily, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                        }
                    } else if (pomoTimeLeft % 60 == 0 && pomoTimeLeft >= 15 * 60) {
                        // Assuming if it's a multiple of 60 and > 15 mins, it's roughly the start state
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onSkip(block) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ColBackground.copy(alpha = 0.5f), contentColor = TextSecondary)
                            ) {
                                Text("Skip", style = TextStyle(fontFamily = InterFamily, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                            }
                            Button(
                                onClick = onPomoStart,
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = ColBackground)
                            ) {
                                Text("Start Focus", style = TextStyle(fontFamily = InterFamily, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onPomoStart,
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ColBackground.copy(alpha = 0.5f), contentColor = TextSecondary)
                            ) {
                                Text("Resume", style = TextStyle(fontFamily = InterFamily, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                            }
                            Button(
                                onClick = { onDone(block) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ColSuccess, contentColor = ColBackground)
                            ) {
                                Text("Done", style = TextStyle(fontFamily = InterFamily, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Upcoming Block Row
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun UpcomingBlockRow(block: RoutineBlock, modifier: Modifier = Modifier) {
    val color = categoryColor(block.category, LocalCadenceColors.current.isDark)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .cadenceSurface(16.dp, 6.dp)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Column {
                Text(
                    text = block.label,
                    style = TextStyle(
                        fontFamily = InterFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = block.category.uppercase(),
                    style = TextStyle(
                        fontFamily = InterFamily,
                        fontSize = 10.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.05.em
                    )
                )
            }
        }

        Text(
            text = formatTime(block.startTime),
            style = TextStyle(
                fontFamily = InterFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary
            )
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Task Row
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun TaskRow(
    task: Task, 
    onToggle: () -> Unit, 
    onEdit: (String) -> Unit, 
    onDelete: () -> Unit, 
    modifier: Modifier = Modifier
) {
    val isDone = task.done
    val textColor by animateColorAsState(
        targetValue = if (isDone) TextSecondary.copy(alpha = 0.5f) else TextPrimary,
        animationSpec = tween(200), label = "taskColor"
    )

    var showEditDialog by remember { mutableStateOf(false) }
    var editValue by remember(task.text) { mutableStateOf(task.text) }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Task", style = TextStyle(color = TextPrimary)) },
            text = {
                BasicTextField(
                    value = editValue,
                    onValueChange = { editValue = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ColBackground)
                        .padding(16.dp),
                    textStyle = TextStyle(fontFamily = InterFamily, fontSize = 15.sp, color = TextPrimary),
                    cursorBrush = SolidColor(ColPrimaryAccent)
                )
            },
            confirmButton = {
                TextButton(onClick = { 
                    if (editValue.isNotBlank()) onEdit(editValue)
                    showEditDialog = false 
                }) { Text("Save", color = ColPrimaryAccent) }
            },
            dismissButton = {
                TextButton(onClick = { 
                    onDelete()
                    showEditDialog = false 
                }) { Text("Delete", color = ColDanger) }
            },
            containerColor = ColSurface
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .cadenceSurface(12.dp, 4.dp)
            .clickable { onToggle() }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(if (isDone) ColSuccess else ColBackground.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isDone) {
                Text("✓", style = TextStyle(fontSize = 14.sp, color = ColBackground, fontWeight = FontWeight.Bold))
            }
        }

        Spacer(Modifier.width(16.dp))

        Text(
            text = task.text,
            style = TextStyle(
                fontFamily = InterFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = textColor,
                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
            ),
            modifier = Modifier.weight(1f)
        )
        
        // Edit button
        TextButton(
            onClick = { showEditDialog = true },
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(32.dp)
        ) {
            Text("✏️", fontSize = 16.sp)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Add Task Row
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun AddTaskRow(onAdd: (String) -> Unit, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf("") }
    
    Row(
        modifier = modifier
            .fillMaxWidth()
            .cadenceSurface(12.dp, 4.dp)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "+",
            style = TextStyle(
                fontFamily = InterFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = ColPrimaryAccent
            ),
            modifier = Modifier.padding(end = 16.dp)
        )
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.weight(1f),
            textStyle = TextStyle(
                fontFamily = InterFamily, 
                fontSize = 15.sp, 
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            ),
            cursorBrush = SolidColor(ColPrimaryAccent),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                if (text.isNotBlank()) { onAdd(text.trim()); text = "" }
            }),
            decorationBox = { inner ->
                if (text.isEmpty()) {
                    Text(
                        "Add a new task...",
                        style = TextStyle(fontFamily = InterFamily, fontSize = 15.sp, color = TextSecondary)
                    )
                }
                inner()
            }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Section Label
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = InterFamily,
            fontSize = 16.sp,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        ),
        modifier = modifier
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Micro-Journal Bottom Sheet Content
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun MicroJournalSheetContent(
    block: RoutineBlock,
    onSave: (String, String) -> Unit,
    onSkip: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf("") }
    val moods = listOf("🚀 Productive", "😎 Flow", "😴 Tired", "🧠 Hard")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text(
            text = "Great job finishing ${block.label}!",
            style = TextStyle(fontFamily = InterFamily, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Take a second to reflect on this session.",
            style = TextStyle(fontFamily = InterFamily, fontSize = 14.sp, color = TextSecondary)
        )
        
        Spacer(Modifier.height(24.dp))
        
        // Mood Tags
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            moods.forEach { mood ->
                val isSelected = selectedMood == mood
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) ColPrimaryAccent else ColBackground)
                        .clickable { selectedMood = mood }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(mood, style = TextStyle(color = if (isSelected) ColBackground else TextPrimary, fontWeight = FontWeight.Medium))
                }
            }
        }
        
        Spacer(Modifier.height(24.dp))
        
        // Note Field
        BasicTextField(
            value = note,
            onValueChange = { note = it },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ColBackground)
                .padding(16.dp)
                .heightIn(min = 100.dp),
            textStyle = TextStyle(fontFamily = InterFamily, fontSize = 15.sp, color = TextPrimary),
            cursorBrush = SolidColor(ColPrimaryAccent),
            decorationBox = { inner ->
                if (note.isEmpty()) Text("Any quick thoughts?", style = TextStyle(color = TextSecondary))
                inner()
            }
        )
        
        Spacer(Modifier.height(32.dp))
        
        // Action Buttons
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onSkip,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ColBackground, contentColor = TextSecondary)
            ) {
                Text("Skip", style = TextStyle(fontWeight = FontWeight.SemiBold))
            }
            Button(
                onClick = { onSave(note, selectedMood) },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ColSuccess, contentColor = ColBackground)
            ) {
                Text("Save & Complete", style = TextStyle(fontWeight = FontWeight.SemiBold))
            }
        }
        
        Spacer(Modifier.height(16.dp))
    }
}
