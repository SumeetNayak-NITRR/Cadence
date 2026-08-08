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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.sumeet.cadence.data.model.Goal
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

import com.sumeet.cadence.ui.viewmodel.TaskFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel(),
    statsViewModel: com.sumeet.cadence.ui.viewmodel.StatsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val statsUiState by statsViewModel.uiState.collectAsStateWithLifecycle()
    val categoryColors by viewModel.categoryColors.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val colors = LocalAppColors.current
    val userName = viewModel.userName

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
    var showAddTaskSheet by remember { mutableStateOf(false) }
    var blockToComplete by remember { mutableStateOf<RoutineBlock?>(null) }
    var showClassDetailSheet by remember { mutableStateOf(false) }
    var showBlockEditorForUpcoming by remember { mutableStateOf(false) }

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
                HomeHeader(streak = uiState.streak, navController = navController, userName = userName)
            }
            
            // ─ Day Progress
            item {
                DayProgressDashboard(
                    blocksDone = uiState.blocksDone,
                    blocksTotal = uiState.blocksTotal,
                    modifier = Modifier.padding(horizontal = Spacing.screen).padding(bottom = Spacing.lg)
                )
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

            // ─ JARVIS Daily Brief Card
            if (uiState.dailyBriefInsight.isNotBlank()) {
                item {
                    DailyBriefCard(
                        goalName = uiState.dailyBriefGoalName,
                        insight = uiState.dailyBriefInsight,
                        isPositive = uiState.dailyBriefIsPositive,
                        modifier = Modifier.padding(horizontal = Spacing.screen)
                    )
                    Spacer(Modifier.height(Spacing.lg))
                }
            }

            // ─ Current Block Card
            item {
                CurrentBlockCard(
                    block = uiState.currentBlock,
                    isPomoRunning = viewModel.isPomoRunning.collectAsStateWithLifecycle().value,
                    pomoTimeLeft = viewModel.pomoTimeLeft.collectAsStateWithLifecycle().value,
                    onStartPomo = { viewModel.startPomodoro() },
                    onPausePomo = { viewModel.pausePomodoro() },
                    onResetPomo = { viewModel.resetPomodoro() },
                    onDone = { 
                        blockToComplete = it
                        if (it.category.equals("college", ignoreCase = true)) {
                            showClassDetailSheet = true
                        } else {
                            showJournalSheet = true 
                        }
                    },
                    onSkip = { viewModel.markBlockSkipped(it) },
                    onCancel = { viewModel.markBlockCancelled(it) },
                    onEmptyAction = { navController.navigate("schedule") },
                    onClickCard = {
                        if (it.category.equals("college", ignoreCase = true)) {
                            blockToComplete = it
                            showClassDetailSheet = true
                        }
                    },
                    userColors = categoryColors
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
                        userColors = categoryColors,
                        modifier = Modifier
                            .padding(horizontal = Spacing.screen, vertical = Spacing.xs)
                            .clickable {
                                blockToComplete = block
                                if (block.category.equals("college", ignoreCase = true)) {
                                    showClassDetailSheet = true
                                } else {
                                    blockToComplete = block
                                    showBlockEditorForUpcoming = true
                                }
                            }
                    )
                }
                item { 
                    Spacer(Modifier.height(Spacing.xl))
                    AppDivider(modifier = Modifier.padding(horizontal = Spacing.screen))
                    Spacer(Modifier.height(Spacing.xl))
                }
            }

            // ─ Tasks Hub
            item {
                Spacer(Modifier.height(Spacing.sm))
                EyebrowSection("Tasks", modifier = Modifier.padding(horizontal = Spacing.screen))
                Spacer(Modifier.height(Spacing.sm))
                TaskFilterRow(
                    currentFilter = uiState.currentFilter,
                    onFilterSelect = { viewModel.setTaskFilter(it) }
                )
                Spacer(Modifier.height(Spacing.md))
            }

            val filteredTasks = uiState.tasks.filter { task ->
                when (uiState.currentFilter) {
                    TaskFilter.ALL -> true
                    TaskFilter.TODAY -> task.dateKey == com.sumeet.cadence.util.todayDateKey()
                    TaskFilter.UPCOMING -> task.dueDate != null && task.dueDate > com.sumeet.cadence.util.todayDateKey()
                    TaskFilter.INBOX -> task.dueDate == null && task.dateKey != com.sumeet.cadence.util.todayDateKey()
                }
            }
            
            val today = com.sumeet.cadence.util.todayDateKey()
            
            if (filteredTasks.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.screen, vertical = Spacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle, 
                            contentDescription = null, 
                            tint = colors.textMuted, 
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        Text(
                            "You're all caught up", 
                            style = LocalAppTypography.current.bodyLarge.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "No tasks in this view.", 
                            style = LocalAppTypography.current.bodyMedium.copy(color = colors.textMuted)
                        )
                    }
                }
            } else {
                items(filteredTasks.size) { index ->
                    val task = filteredTasks[index]
                    val isOverdue = !task.done && task.dueDate != null && task.dueDate!! < today
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.toggleTask(task.id) }
                            .padding(horizontal = Spacing.screen, vertical = 16.dp),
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
                            tint = if (isOverdue) Color(0xFFEF5350) else checkColor,
                            modifier = Modifier.size(24.dp)
                        )
                        
                        Spacer(Modifier.width(16.dp))
                        
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.text,
                                style = LocalAppTypography.current.bodyMedium.copy(
                                    color = if (task.done) colors.textSecondary else colors.textPrimary,
                                    textDecoration = if (task.done) TextDecoration.LineThrough else null
                                )
                            )
                            
                            if (task.dueDate != null || task.linkedGoalId != null || isOverdue) {
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (isOverdue) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xFFEF5350).copy(alpha = 0.12f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                "OVERDUE",
                                                style = LocalAppTypography.current.caption.copy(
                                                    color = Color(0xFFEF5350),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    } else if (task.dueDate != null) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.Event, contentDescription = null, modifier = Modifier.size(12.dp), tint = if (task.done) colors.textMuted else colors.primary)
                                            Spacer(Modifier.width(4.dp))
                                            Text(task.dueDate!!, style = LocalAppTypography.current.caption.copy(color = if (task.done) colors.textMuted else colors.primary))
                                        }
                                    }
                                    if (task.linkedGoalId != null) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(12.dp), tint = colors.textMuted)
                                            Spacer(Modifier.width(4.dp))
                                            Text("Goal", style = LocalAppTypography.current.caption.copy(color = colors.textMuted))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (index < filteredTasks.size - 1) {
                        HorizontalDivider(color = colors.outline.copy(alpha = 0.5f), thickness = 0.5.dp, modifier = Modifier.padding(horizontal = Spacing.screen))
                    }
                }
            }
        }
        
        // ─ Micro-Journal Bottom Sheet
        if (showJournalSheet && blockToComplete != null) {
            ModalBottomSheet(
                onDismissRequest = { showJournalSheet = false },
                sheetState = sheetState,
                containerColor = colors.surface
            ) {
                MicroJournalSheetContent(
                    block = blockToComplete!!,
                    activeGoals = uiState.activeGoals,
                    onSave = { note, mood, goalId ->
                        viewModel.markBlockDone(blockToComplete!!, goalId)
                        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (!sheetState.isVisible) showJournalSheet = false
                        }
                    },
                    onSkip = {
                        viewModel.markBlockSkipped(blockToComplete!!)
                        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (!sheetState.isVisible) showJournalSheet = false
                        }
                    }
                )
            }
        }
        
        if (showClassDetailSheet && blockToComplete != null) {
            ModalBottomSheet(
                onDismissRequest = { showClassDetailSheet = false },
                sheetState = sheetState,
                containerColor = colors.surface,
                dragHandle = { BottomSheetDefaults.DragHandle(color = colors.textMuted) }
            ) {
                val blockId = blockToComplete!!.id
                val classTasks = uiState.tasks.filter { it.linkedBlockId == blockId }
                // Pull attendance from StatsViewModel logic
                val classLabel = blockToComplete!!.label
                val attendanceStat = statsUiState.classAttendance.find { it.blockLabel == classLabel }
                val attendancePercent = attendanceStat?.percentage
                
                RoutineBlockDetailSheet(
                    block = blockToComplete!!,
                    attendancePercent = attendancePercent,
                    tasks = classTasks,
                    onSaveLocation = { loc -> viewModel.updateBlockLocation(blockId, loc) },
                    onSaveDescription = { desc -> viewModel.updateBlockDescription(blockId, desc) },
                    onAddTask = { text -> viewModel.addTask(text, linkedBlockId = blockId) },
                    onMarkPresent = {
                        viewModel.markBlockDone(blockToComplete!!, null)
                        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (!sheetState.isVisible) showClassDetailSheet = false
                        }
                    },
                    onMarkAbsent = {
                        viewModel.markBlockSkipped(blockToComplete!!)
                        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (!sheetState.isVisible) showClassDetailSheet = false
                        }
                    },
                    onMarkHoliday = {
                        viewModel.markBlockCancelled(blockToComplete!!)
                        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (!sheetState.isVisible) showClassDetailSheet = false
                        }
                    },
                    onTaskToggle = { task -> viewModel.toggleTask(task.id) }
                )
            }
        }

        // ─ Add Task FAB
        FloatingActionButton(
            onClick = { showAddTaskSheet = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = Spacing.screen, bottom = 100.dp),
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            shape = CircleShape
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Task")
        }

        // Add Task Bottom Sheet
        if (showAddTaskSheet) {
            ModalBottomSheet(
                onDismissRequest = { showAddTaskSheet = false },
                sheetState = sheetState,
                containerColor = colors.surface,
                dragHandle = { BottomSheetDefaults.DragHandle(color = colors.textMuted) }
            ) {
                AddTaskBottomSheet(
                    onAdd = { text, priority, dueDate ->
                        viewModel.addTask(text, null, priority, dueDate)
                        showAddTaskSheet = false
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
private fun HomeHeader(streak: Int, navController: NavController, userName: String?) {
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

    val firstName = userName?.split(" ")?.firstOrNull()?.takeIf { it.isNotBlank() }
    val greetingText = if (firstName != null) "$greeting, $firstName" else greeting

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.screen, end = Spacing.screen, top = 52.dp, bottom = Spacing.xl),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = greetingText,
                style = typo.bodyMedium.copy(color = colors.textSecondary)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMM")),
                style = typo.headingLarge.copy(color = colors.textPrimary)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Streak badge — glowing fire pill
            if (streak > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.full))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFFF6B35), Color(0xFFFF9F0A))
                            )
                        )
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Color(0xFFFF6B35).copy(alpha = 0.4f), Color.Transparent),
                                    radius = size.maxDimension
                                )
                            )
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("🔥", style = typo.caption)
                        Text(
                            text = "$streak",
                            style = typo.labelLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
            
            // Goals icon button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .clickable { navController.navigate("goals") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Flag,
                    contentDescription = "Goals",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            // Profile icon button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .clickable { navController.navigate("profile") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = "Profile",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Day Progress Dashboard
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun DayProgressDashboard(blocksDone: Int, blocksTotal: Int, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    val percent = if (blocksTotal > 0) (blocksDone * 100 / blocksTotal) else 0
    val animatedProgress by animateFloatAsState(
        targetValue = if (blocksTotal > 0) blocksDone.toFloat() / blocksTotal.toFloat() else 0f,
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "dayProgress"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Today's Progress",
                style = typo.eyebrow.copy(color = colors.textMuted)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.full))
                    .background(colors.primary.copy(alpha = 0.15f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "$blocksDone / $blocksTotal  ·  $percent%",
                    style = typo.caption.copy(
                        color = colors.primary,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        // Animated pill progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(Radius.full))
                .background(colors.surface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(8.dp)
                    .clip(RoundedCornerShape(Radius.full))
                    .background(
                        Brush.horizontalGradient(
                            listOf(colors.primary, colors.primary.copy(alpha = 0.7f))
                        )
                    )
            )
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
    onStartPomo: () -> Unit,
    onPausePomo: () -> Unit,
    onResetPomo: () -> Unit,
    onDone: (RoutineBlock) -> Unit,
    onSkip: (RoutineBlock) -> Unit,
    onCancel: (RoutineBlock) -> Unit,
    onEmptyAction: () -> Unit,
    onClickCard: (RoutineBlock) -> Unit = {},
    userColors: Map<String, String> = emptyMap()
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val isNeum = LocalIsNeumorphic.current
    
    val accentColor = block?.let { categoryColor(it.category, userColors) } ?: colors.primary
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
            ),
            onClick = { block?.let { onClickCard(it) } }
        ) {
            if (block == null) {
                // Empty state
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally, 
                    modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xl)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle, 
                        contentDescription = null, 
                        tint = colors.primary, 
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(Spacing.md))
                    Text(
                        "Build Your Routine",
                        style = typo.headingMedium.copy(color = colors.textPrimary)
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        "Cadence tracks your time and blocks distractions based on your schedule.",
                        style = typo.bodyMedium.copy(color = colors.textSecondary, textAlign = TextAlign.Center),
                        modifier = Modifier.padding(horizontal = Spacing.lg)
                    )
                    Spacer(Modifier.height(Spacing.lg))
                    Button(
                        onClick = onEmptyAction,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                        shape = RoundedCornerShape(Radius.full)
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add a Routine Block", style = typo.labelLarge)
                    }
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
                    
                    Spacer(Modifier.height(Spacing.xl))

                    // Pomodoro Timer UI
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.md))
                            .background(if (isNeum) Color.Transparent else colors.background)
                            .then(if (isNeum) Modifier.neumorphicInset(Radius.md) else Modifier)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val mins = pomoTimeLeft / 60
                        val secs = pomoTimeLeft % 60
                        val timeString = String.format("%02d:%02d", mins, secs)
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Timer, contentDescription = "Pomodoro", tint = colors.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(timeString, style = typo.headingMedium.copy(color = colors.textPrimary, letterSpacing = 1.sp))
                        }
                        
                        Row {
                            // Fullscreen flip clock toggle
                            val context = LocalContext.current
                            IconButton(onClick = { 
                                val intent = android.content.Intent(context, com.sumeet.cadence.ui.screen.FlipClockActivity::class.java)
                                context.startActivity(intent)
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Fullscreen, 
                                    contentDescription = "Fullscreen", 
                                    tint = colors.textPrimary
                                )
                            }
                            
                            if (isPomoRunning) {
                                IconButton(onClick = onPausePomo) {
                                    Icon(Icons.Outlined.Pause, contentDescription = "Pause", tint = colors.textPrimary)
                                }
                            } else {
                                IconButton(onClick = onStartPomo) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = "Start", tint = colors.textPrimary)
                                }
                            }
                            IconButton(onClick = onResetPomo) {
                                Icon(Icons.Outlined.Stop, contentDescription = "Stop", tint = colors.textMuted)
                            }
                        }
                    }

                    Spacer(Modifier.height(Spacing.lg))
                    HorizontalDivider(color = colors.outline, thickness = 0.5.dp)
                    Spacer(Modifier.height(Spacing.sm))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (block.category.equals("college", ignoreCase = true)) {
                            TextButton(onClick = { onCancel(block) }) {
                                Text("Cancelled", style = typo.labelLarge.copy(color = colors.textSecondary))
                            }
                            Spacer(Modifier.width(Spacing.sm))
                            TextButton(onClick = { onSkip(block) }) {
                                Text("Absent", style = typo.labelLarge.copy(color = colors.textSecondary))
                            }
                            Spacer(Modifier.width(Spacing.sm))
                            Button(
                                onClick = { onDone(block) },
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                shape = RoundedCornerShape(Radius.full)
                            ) {
                                Text("Attended", style = typo.labelLarge.copy(color = colors.onPrimary))
                            }
                        } else {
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
}

// ─────────────────────────────────────────────────────────────────────────────
// Upcoming Blocks
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun UpcomingBlockRow(block: RoutineBlock, modifier: Modifier = Modifier, userColors: Map<String, String> = emptyMap()) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val catColor = categoryColor(block.category, userColors)

    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Time column
        Column(
            modifier = Modifier.width(52.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                block.startTime,
                style = typo.monoNumbers.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp
                )
            )
            Text(
                block.endTime,
                style = typo.caption.copy(color = colors.textMuted)
            )
        }

        Spacer(Modifier.width(12.dp))

        // Colored left accent line
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(Radius.full))
                .background(catColor)
        )

        Spacer(Modifier.width(12.dp))

        // Content
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = block.label,
                    style = typo.bodyMedium.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = block.category.replaceFirstChar { it.uppercase() },
                    style = typo.caption.copy(color = colors.textSecondary)
                )
            }

            Spacer(Modifier.width(8.dp))

            // Duration pill
            val start = LocalTime.parse(block.startTime.take(5), DateTimeFormatter.ofPattern("HH:mm"))
            val end = LocalTime.parse(block.endTime.take(5), DateTimeFormatter.ofPattern("HH:mm"))
            val duration = java.time.Duration.between(start, end).toMinutes()
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.full))
                    .background(catColor.copy(alpha = 0.15f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (duration >= 60) "${duration / 60}h ${duration % 60}m".replace(" 0m", "")
                           else "${duration}m",
                    style = typo.caption.copy(color = catColor, fontWeight = FontWeight.SemiBold)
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

    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onToggle, modifier = Modifier.size(32.dp)) {
            androidx.compose.animation.AnimatedContent(targetState = task.done, label = "checkbox") { done ->
                if (done) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Done",
                        tint = colors.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Circle,
                        contentDescription = "Pending",
                        tint = colors.textMuted
                    )
                }
            }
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
            val textAlpha by animateFloatAsState(if (task.done) 0.5f else 1f, label = "textAlpha")
            Text(
                text = task.text,
                modifier = Modifier.weight(1f).clickable { isEditing = true }.alpha(textAlpha),
                style = typo.bodyMedium.copy(
                    color = colors.textPrimary,
                    textDecoration = if (task.done) TextDecoration.LineThrough else null
                )
            )
        }
        
        // Priority icon
        val priorityColor = when (task.priority) {
            2 -> Color(0xFFFF5252) // High (Red)
            1 -> Color(0xFFFFCA28) // Medium (Amber)
            else -> colors.textMuted // Low (Muted)
        }
        Icon(
            imageVector = if (task.priority > 0) Icons.Outlined.StarBorder else Icons.Outlined.Circle,
            contentDescription = "Priority",
            tint = priorityColor,
            modifier = Modifier.size(20.dp)
        )
    }
    
    // Display Due Date and Goal underneath if available
    if (task.dueDate != null || task.linkedGoalId != null) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 40.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (task.dueDate != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(12.dp), tint = colors.textSecondary)
                    Spacer(Modifier.width(4.dp))
                    Text(task.dueDate, style = typo.caption.copy(color = colors.textSecondary))
                }
            }
            if (task.dueDate != null && task.linkedGoalId != null) {
                Spacer(Modifier.width(12.dp))
            }
            if (task.linkedGoalId != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(12.dp), tint = colors.primary)
                    Spacer(Modifier.width(4.dp))
                    Text("Goal Linked", style = typo.caption.copy(color = colors.primary))
                }
            }
        }
    }
}

@Composable
fun AddTaskRow(
    activeGoals: List<Goal>,
    onAdd: (String, String?, Int, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    var text by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var selectedGoal by remember { mutableStateOf<Goal?>(null) }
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
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.sm)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add Task",
                tint = colors.primary,
                modifier = Modifier.size(24.dp).padding(start = 4.dp)
            )
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.weight(1f),
                textStyle = typo.bodyMedium.copy(color = colors.textPrimary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (text.isNotBlank()) {
                            onAdd(text, selectedGoal?.id, priority, dueDate)
                            text = ""
                            selectedGoal = null
                            priority = 0
                            dueDate = null
                        }
                    }
                ),
                decorationBox = { innerTextField ->
                    if (text.isEmpty()) {
                        Text("Add a new task...", style = typo.bodyMedium.copy(color = colors.textMuted))
                    }
                    innerTextField()
                }
            )
        }

        if (text.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 36.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Priority Button
                val pColor = when(priority) {
                    2 -> Color(0xFFFF5252)
                    1 -> Color(0xFFFFCA28)
                    else -> colors.textMuted
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(pColor.copy(alpha = 0.1f))
                        .clickable { priority = (priority + 1) % 3 }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(if (priority > 0) Icons.Outlined.StarBorder else Icons.Outlined.Circle, contentDescription = null, modifier = Modifier.size(14.dp), tint = pColor)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when(priority) { 2 -> "High"; 1 -> "Medium"; else -> "Low" },
                        style = typo.caption.copy(color = pColor, fontWeight = FontWeight.Medium)
                    )
                }

                // Due Date Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceHigh)
                        .clickable { datePickerDialog.show() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.textPrimary)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = dueDate ?: "Due Date",
                        style = typo.caption.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium)
                    )
                }

                // Goal Button (if goals exist)
                if (activeGoals.isNotEmpty()) {
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.primary.copy(alpha = 0.1f))
                                .clickable { expanded = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.primary)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = selectedGoal?.label ?: "Goal",
                                style = typo.caption.copy(color = colors.primary, fontWeight = FontWeight.Medium),
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 80.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            modifier = Modifier.background(colors.surface)
                        ) {
                            DropdownMenuItem(
                                text = { Text("None", color = colors.textPrimary) },
                                onClick = { selectedGoal = null; expanded = false }
                            )
                            activeGoals.forEach { goal ->
                                DropdownMenuItem(
                                    text = { Text(goal.label, color = colors.textPrimary) },
                                    onClick = { selectedGoal = goal; expanded = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Removed DayProgressFooter

// ─────────────────────────────────────────────────────────────────────────────
// Micro-Journal Bottom Sheet
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun MicroJournalSheetContent(
    block: RoutineBlock,
    activeGoals: List<Goal>,
    onSave: (String, String, String?) -> Unit,
    onSkip: () -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    var note by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf<String?>(null) }
    var selectedGoal by remember { mutableStateOf<Goal?>(null) }
    var expanded by remember { mutableStateOf(false) }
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
                .height(80.dp)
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
        
        if (activeGoals.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.md))
            Text("Did you work towards a goal?", style = typo.labelMedium.copy(color = colors.textSecondary))
            Spacer(Modifier.height(8.dp))
            Box {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceHigh)
                        .clickable { expanded = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = selectedGoal?.label ?: "Select a Goal",
                        style = typo.bodyMedium.copy(color = colors.textPrimary)
                    )
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.primary)
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.background(colors.surface)
                ) {
                    DropdownMenuItem(
                        text = { Text("None", color = colors.textPrimary) },
                        onClick = { selectedGoal = null; expanded = false }
                    )
                    activeGoals.forEach { goal ->
                        DropdownMenuItem(
                            text = { Text(goal.label, color = colors.textPrimary) },
                            onClick = { selectedGoal = goal; expanded = false }
                        )
                    }
                }
            }
        }
        
        Spacer(Modifier.height(Spacing.xl))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onSkip) {
                Text("Skip", style = typo.labelLarge.copy(color = colors.textSecondary))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { onSave(note, selectedMood ?: "", selectedGoal?.id) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) {
                Text("Save", style = typo.labelLarge.copy(color = colors.onPrimary))
            }
        }
        Spacer(Modifier.height(Spacing.xxl))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// JARVIS Daily Brief Card
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun DailyBriefCard(
    goalName: String,
    insight: String,
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    val accentColor = if (isPositive) Color(0xFF4CAF50) else Color(0xFFFF8C42)
    val bgColor = accentColor.copy(alpha = 0.08f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Accent left bar
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor)
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isPositive) "✦ JARVIS" else "⚡ JARVIS",
                        style = typo.caption.copy(
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = goalName,
                    style = typo.labelMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.SemiBold),
                    maxLines = 1
                )
                Text(
                    text = insight,
                    style = typo.caption.copy(color = colors.textSecondary),
                    maxLines = 2
                )
            }
        }
    }
}
