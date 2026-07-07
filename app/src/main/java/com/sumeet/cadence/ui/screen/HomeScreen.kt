package com.sumeet.cadence.ui.screen

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.sumeet.cadence.data.model.RoutineBlock
import com.sumeet.cadence.data.model.Task
import com.sumeet.cadence.ui.component.*
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.viewmodel.HomeViewModel
import com.sumeet.cadence.util.PermissionHelper
import com.sumeet.cadence.util.blockProgress
import com.sumeet.cadence.util.minutesLeft
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val colors = LocalAppColors.current

    // Notification Permission Launcher
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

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

    LaunchedEffect(Unit) { viewModel.loadStreak() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            // ─ Header
            item {
                HomeHeader(streak = uiState.streak, navController = navController)
            }

            // ─ Permissions banner
            if (!hasPermissions) {
                item {
                    Box(modifier = Modifier.padding(horizontal = Spacing.screen)) {
                        PermissionsBanner(
                            onGrantClicked = {
                                if (!PermissionHelper.hasUsageStatsPermission(context))
                                    PermissionHelper.openUsageStatsSettings(context)
                                else if (!PermissionHelper.hasOverlayPermission(context))
                                    PermissionHelper.openOverlaySettings(context)
                            }
                        )
                    }
                    Spacer(Modifier.height(Spacing.xl))
                }
            }

            // ─ Current Block Card
            item {
                CurrentBlockCard(
                    block = uiState.currentBlock,
                    isPomoRunning = viewModel.isPomoRunning.collectAsStateWithLifecycle().value,
                    pomoTimeLeft = viewModel.pomoTimeLeft.collectAsStateWithLifecycle().value,
                    onDone = { 
                        blockToComplete = it
                        showJournalSheet = true 
                    },
                    onSkip = { viewModel.markBlockSkipped(it) }
                )
                Spacer(Modifier.height(Spacing.xl))
                AppDivider(modifier = Modifier.padding(horizontal = Spacing.screen))
                Spacer(Modifier.height(Spacing.xl))
            }

            // ─ Upcoming Blocks
            if (uiState.upcomingBlocks.isNotEmpty()) {
                item {
                    EyebrowSection("Upcoming", modifier = Modifier.padding(horizontal = Spacing.screen))
                    Spacer(Modifier.height(Spacing.md))
                }
                items(uiState.upcomingBlocks) { block ->
                    UpcomingBlockRow(
                        block = block,
                        modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs)
                    )
                }
                item { 
                    Spacer(Modifier.height(Spacing.xl))
                    AppDivider(modifier = Modifier.padding(horizontal = Spacing.screen))
                    Spacer(Modifier.height(Spacing.xl))
                }
            }

            // ─ Tasks
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.screen),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EyebrowSection("Tasks", modifier = Modifier)
                    if (uiState.tasksTotal > 0) {
                        Text(
                            text = "${uiState.tasksDone}/${uiState.tasksTotal} done",
                            style = LocalAppTypography.current.caption.copy(
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.sm))
            }
            items(uiState.tasks) { task ->
                TaskRow(
                    task = task,
                    onToggle = { viewModel.toggleTask(task.id) },
                    onEdit = { newText -> viewModel.updateTask(task.id, newText) },
                    onDelete = { viewModel.deleteTask(task.id) },
                    modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs)
                )
            }
            item {
                AddTaskRow(
                    onAdd = { viewModel.addTask(it) },
                    modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs)
                )
            }
        }
        
        // DayProgressFooter at bottom above nav
        DayProgressFooter(
            blocksDone = uiState.blocksDone,
            blocksTotal = uiState.blocksTotal,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp) // Leave space for bottom nav
        )
        
        // ─ Micro-Journal Bottom Sheet
        if (showJournalSheet && blockToComplete != null) {
            ModalBottomSheet(
                onDismissRequest = { showJournalSheet = false },
                sheetState = sheetState,
                containerColor = colors.surface
            ) {
                MicroJournalSheetContent(
                    block = blockToComplete!!,
                    onSave = { note, mood ->
                        viewModel.markBlockDone(blockToComplete!!)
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
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    var greeting by remember { mutableStateOf("") }
    
    LaunchedEffect(Unit) {
        val hour = LocalTime.now().hour
        greeting = when (hour) {
            in 5..11  -> "Good Morning"
            in 12..17 -> "Good Afternoon"
            in 18..21 -> "Good Evening"
            else      -> "Late Night"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.screen, end = Spacing.screen, top = 52.dp, bottom = Spacing.xl),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = greeting,
                style = typo.bodyMedium.copy(color = colors.textSecondary)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMM")),
                style = typo.headingLarge.copy(color = colors.textPrimary)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Streak badge
            if (streak > 0) {
                TrendBadge(
                    text = "$streak",
                    positive = true
                )
            }
            
            // Goals
            IconButton(
                onClick = { navController.navigate("goals") },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surface)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Flag,
                    contentDescription = "Goals",
                    tint = colors.textPrimary
                )
            }
            
            // Profile / Settings
            IconButton(
                onClick = { navController.navigate("profile") },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surface)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = "Profile",
                    tint = colors.textPrimary
                )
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
    onDone: (RoutineBlock) -> Unit,
    onSkip: (RoutineBlock) -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val isNeum = LocalIsNeumorphic.current
    
    val accentColor = block?.let { categoryColor(it.category) } ?: colors.primary
    val progress by animateFloatAsState(
        targetValue = block?.let { blockProgress(it.startTime, it.endTime) } ?: 0f,
        animationSpec = tween(600), label = "progress"
    )

    Box(modifier = Modifier.padding(horizontal = Spacing.screen)) {
        AppCard(
            modifier = Modifier.fillMaxWidth().then(
                if (isNeum) Modifier.drawBehind {
                    // Teal left border accent in Light mode
                    drawLine(
                        color = accentColor,
                        start = Offset(0f, 20f),
                        end = Offset(0f, size.height - 20f),
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                } else Modifier.drawBehind {
                    // Subtle glow in dark mode
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.15f), Color.Transparent),
                            center = Offset(size.width / 2, size.height / 2),
                            radius = size.width
                        )
                    )
                }
            )
        ) {
            if (block == null) {
                // Empty state
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xl)) {
                    Text(
                        "No active block",
                        style = typo.headingMedium.copy(color = colors.textPrimary)
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    Text(
                        "Free time — enjoy it",
                        style = typo.bodyMedium.copy(color = colors.textSecondary)
                    )
                }
            } else {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryChip(category = block.category)
                        Text(
                            text = minutesLeft(block.endTime),
                            style = typo.bodyMedium.copy(color = colors.textSecondary, fontWeight = FontWeight.Medium)
                        )
                    }

                    Spacer(Modifier.height(Spacing.lg))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = block.label,
                                style = typo.displayMedium.copy(color = colors.textPrimary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${block.startTime} — ${block.endTime}",
                                style = typo.monoNumbers.copy(color = colors.textSecondary)
                            )
                        }
                        
                        // 56dp Circular Progress
                        CircularProgressRing(
                            progress = progress,
                            size = 56.dp,
                            strokeWidth = 6.dp,
                            color = accentColor
                        )
                    }

                    Spacer(Modifier.height(Spacing.lg))
                    AppProgressBar(progress = progress, color = accentColor)
                    Spacer(Modifier.height(Spacing.lg))
                    Divider(color = colors.outline, thickness = 0.5.dp)
                    Spacer(Modifier.height(Spacing.sm))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { onSkip(block) }) {
                            Text("Skip", style = typo.labelLarge.copy(color = colors.textSecondary))
                        }
                        Spacer(Modifier.width(Spacing.sm))
                        Button(
                            onClick = { onDone(block) },
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                            shape = RoundedCornerShape(Radius.full)
                        ) {
                            Text("Complete", style = typo.labelLarge.copy(color = colors.onPrimary))
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Upcoming Blocks
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun UpcomingBlockRow(block: RoutineBlock, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val catColor = categoryColor(block.category)
    
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Time column
        Column(modifier = Modifier.width(56.dp)) {
            Text(block.startTime, style = typo.monoNumbers.copy(color = colors.textPrimary))
        }
        
        AppCard(
            modifier = Modifier.weight(1f).padding(start = 8.dp),
            cornerRadius = Radius.md
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.sm, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    CategoryDot(category = block.category, size = 10.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = block.label,
                        style = typo.bodyMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium),
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                
                // Duration pill
                val start = LocalTime.parse(block.startTime.take(5), DateTimeFormatter.ofPattern("HH:mm"))
                val end = LocalTime.parse(block.endTime.take(5), DateTimeFormatter.ofPattern("HH:mm"))
                val duration = java.time.Duration.between(start, end).toMinutes()
                
                Text(
                    text = "${duration}m",
                    style = typo.caption.copy(color = colors.textSecondary)
                )
            }
        }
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
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    var isEditing by remember { mutableStateOf(false) }
    var editText by remember { mutableStateOf(task.text) }

    AppCard(modifier = modifier, cornerRadius = Radius.md) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggle, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = if (task.done) Icons.Outlined.CheckCircle else Icons.Outlined.Circle,
                    contentDescription = "Toggle",
                    tint = if (task.done) colors.primary else colors.textMuted
                )
            }
            Spacer(Modifier.width(8.dp))
            
            if (isEditing) {
                BasicTextField(
                    value = editText,
                    onValueChange = { editText = it },
                    modifier = Modifier.weight(1f),
                    textStyle = typo.bodyMedium.copy(color = colors.textPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            isEditing = false
                            if (editText.isNotBlank() && editText != task.text) onEdit(editText)
                        }
                    )
                )
            } else {
                Text(
                    text = task.text,
                    modifier = Modifier.weight(1f).clickable { isEditing = true },
                    style = typo.bodyMedium.copy(
                        color = if (task.done) colors.textMuted else colors.textPrimary,
                        textDecoration = if (task.done) TextDecoration.LineThrough else null
                    )
                )
            }
            
            // Star priority icon (placeholder for now)
            IconButton(onClick = {}, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Outlined.StarBorder,
                    contentDescription = "Priority",
                    tint = colors.textMuted
                )
            }
        }
    }
}

@Composable
fun AddTaskRow(onAdd: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val isNeum = LocalIsNeumorphic.current
    var text by remember { mutableStateOf("") }
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isNeum)
                    Modifier.neumorphicInset(Radius.md)
                else
                    Modifier
                        .clip(RoundedCornerShape(Radius.md))
                        .background(colors.surface)
                        .border(1.dp, colors.outline.copy(alpha = 0.3f), RoundedCornerShape(Radius.md))
            )
            .padding(horizontal = Spacing.md, vertical = Spacing.md)
    ) {
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            textStyle = typo.bodyMedium.copy(color = colors.textPrimary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (text.isNotBlank()) {
                        onAdd(text)
                        text = ""
                    }
                }
            ),
            decorationBox = { innerTextField ->
                if (text.isEmpty()) {
                    Text("Add a task...", style = typo.bodyMedium.copy(color = colors.textMuted))
                }
                innerTextField()
            }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Day Progress Footer
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun DayProgressFooter(blocksDone: Int, blocksTotal: Int, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val isNeum = LocalIsNeumorphic.current
    
    val progress = if (blocksTotal > 0) blocksDone.toFloat() / blocksTotal.toFloat() else 0f
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screen)
            .then(
                if (isNeum)
                    Modifier.neumorphicSurface(Radius.full)
                else
                    Modifier
                        .clip(RoundedCornerShape(Radius.full))
                        .background(colors.surface)
                        .border(0.5.dp, colors.outline, RoundedCornerShape(Radius.full))
            )
            .padding(horizontal = Spacing.lg, vertical = Spacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Day Progress", style = typo.labelLarge.copy(color = colors.textPrimary))
            Spacer(Modifier.width(16.dp))
            Box(modifier = Modifier.weight(1f)) {
                AppProgressBar(progress = progress, color = colors.primary)
            }
            Spacer(Modifier.width(16.dp))
            Text("$blocksDone/$blocksTotal", style = typo.monoNumbers.copy(color = colors.textSecondary))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Micro-Journal Bottom Sheet
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun MicroJournalSheetContent(
    block: RoutineBlock,
    onSave: (String, String) -> Unit,
    onSkip: () -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    var note by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf<String?>(null) }
    val moods = listOf("🔥", "👍", "😐", "🥱", "👎")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.screen)
    ) {
        Text(
            text = "Block Complete",
            style = typo.headingLarge.copy(color = colors.textPrimary)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "How did '${block.label}' go?",
            style = typo.bodyMedium.copy(color = colors.textSecondary)
        )
        
        Spacer(Modifier.height(Spacing.xl))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            moods.forEach { mood ->
                val isSelected = mood == selectedMood
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.primary.copy(alpha = 0.2f) else Color.Transparent)
                        .clickable { selectedMood = mood },
                    contentAlignment = Alignment.Center
                ) {
                    Text(mood, fontSize = 24.sp)
                }
            }
        }
        
        Spacer(Modifier.height(Spacing.xl))
        
        BasicTextField(
            value = note,
            onValueChange = { note = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .clip(RoundedCornerShape(Radius.md))
                .background(colors.surface)
                .padding(Spacing.md),
            textStyle = typo.bodyMedium.copy(color = colors.textPrimary),
            decorationBox = { innerTextField ->
                if (note.isEmpty()) {
                    Text("Add a quick note... (optional)", style = typo.bodyMedium.copy(color = colors.textMuted))
                }
                innerTextField()
            }
        )
        
        Spacer(Modifier.height(Spacing.xxl))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onSkip) {
                Text("Skip", style = typo.labelLarge.copy(color = colors.textSecondary))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { onSave(note, selectedMood ?: "") },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) {
                Text("Save", style = typo.labelLarge.copy(color = colors.onPrimary))
            }
        }
        Spacer(Modifier.height(Spacing.xxl))
    }
}
