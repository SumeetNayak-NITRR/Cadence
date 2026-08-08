package com.sumeet.cadence.ui.screen

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sumeet.cadence.data.model.RoutineBlock
import com.sumeet.cadence.ui.component.*
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.viewmodel.HomeViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun TimetableScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val allBlocksFlow by viewModel.allBlocksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val categoryColors by viewModel.categoryColors.collectAsStateWithLifecycle()
    
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    var blockToEdit by remember { mutableStateOf<RoutineBlock?>(null) }
    var showBlockEditor by remember { mutableStateOf(false) }
    
    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    
    val filteredBlocks = remember(allBlocksFlow, selectedDate) {
        val dayVal = selectedDate.dayOfWeek.value
        allBlocksFlow.filter { dayVal in it.days }.sortedBy { it.startTime }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.screen, end = Spacing.screen, top = 52.dp, bottom = Spacing.xl),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Schedule",
                    style = typo.headingLarge.copy(color = colors.textPrimary)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    // Import schedule button
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(Radius.full))
                            .background(colors.surface)
                            .clickable { viewModel.injectUserTimetable() }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("📥", fontSize = 14.sp)
                            Text(
                                "Import",
                                style = typo.labelMedium.copy(color = colors.textSecondary)
                            )
                        }
                    }

                    // Add block button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(Radius.full))
                            .background(colors.primary)
                            .clickable {
                                blockToEdit = null
                                showBlockEditor = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add Block",
                            tint = colors.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            
            // Week Strip
            WeekStrip(selectedDate = selectedDate, onDateSelected = { selectedDate = it })
            
            Spacer(Modifier.height(Spacing.xxl))
            
            val listState = rememberLazyListState()
            
            // Auto-scroll to current block if it's today
            LaunchedEffect(filteredBlocks, selectedDate, uiState.currentBlock) {
                if (selectedDate == today && uiState.currentBlock != null) {
                    val currentIndex = filteredBlocks.indexOfFirst { it.id == uiState.currentBlock?.id }
                    if (currentIndex != -1) {
                        listState.animateScrollToItem(currentIndex)
                    }
                }
            }

            // Timetable list
            val isToday = selectedDate == today
            val now = LocalTime.now()
            val nowStr = now.format(DateTimeFormatter.ofPattern("HH:mm"))
            
            // Split blocks into past and future (only meaningful for today)
            val pastBlocks = if (isToday) filteredBlocks.filter { block ->
                val endTime = try { LocalTime.parse(block.endTime.take(5), DateTimeFormatter.ofPattern("HH:mm")) } catch (e: Exception) { LocalTime.MIN }
                endTime.isBefore(now) && block.id != uiState.currentBlock?.id
            } else emptyList()
            
            val currentAndFutureBlocks = filteredBlocks.filter { it !in pastBlocks }
            
            var showPastBlocks by remember { mutableStateOf(false) }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 120.dp)
            ) {
                if (filteredBlocks.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillParentMaxWidth().padding(top = 80.dp, start = Spacing.screen, end = Spacing.screen),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(80.dp).background(colors.surface, androidx.compose.foundation.shape.CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = colors.primary, modifier = Modifier.size(40.dp))
                            }
                            Spacer(Modifier.height(Spacing.lg))
                            Text(
                                "Design Your Day",
                                style = typo.headingMedium.copy(color = colors.textPrimary)
                            )
                            Spacer(Modifier.height(Spacing.xs))
                            Text(
                                "Tap the + button below to add your first routine block and start tracking your focus.",
                                style = typo.bodyMedium.copy(color = colors.textSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            )
                        }
                    }
                } else {
                    // Past blocks collapse header
                    if (pastBlocks.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showPastBlocks = !showPastBlocks }
                                    .padding(horizontal = Spacing.screen, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (showPastBlocks) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (showPastBlocks) "Hide past blocks" else "${pastBlocks.size} past block${if (pastBlocks.size > 1) "s" else ""}",
                                    style = typo.caption.copy(color = colors.textMuted)
                                )
                            }
                        }
                        if (showPastBlocks) {
                            items(pastBlocks) { block ->
                                val blockStatus = when {
                                    uiState.completedBlockIds.contains(block.id) -> "done"
                                    else -> null
                                }
                                ScheduleBlockRow(
                                    block = block,
                                    isCurrent = false,
                                    isPast = true,
                                    blockStatus = blockStatus,
                                    categoryColors = categoryColors,
                                    onClick = { blockToEdit = block; showBlockEditor = true }
                                )
                            }
                        }
                    }

                    items(currentAndFutureBlocks) { block ->
                        val isCurrent = isToday && block.id == uiState.currentBlock?.id
                        val isPast = isToday && uiState.completedBlockIds.contains(block.id)
                        val blockStatus = when {
                            isPast -> "done"
                            else -> null
                        }
                        
                        // "NOW" separator line before the first future block after current
                        val isNowLineBlock = isToday && !isCurrent && !isPast &&
                            currentAndFutureBlocks.indexOf(block) == 0 && pastBlocks.isNotEmpty()

                        if (isNowLineBlock) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.screen, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(Radius.full))
                                        .background(colors.primary)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("NOW", style = typo.caption.copy(color = colors.onPrimary, fontWeight = FontWeight.Bold))
                                }
                                Spacer(Modifier.width(8.dp))
                                HorizontalDivider(color = colors.primary, thickness = 1.dp)
                            }
                        }

                        ScheduleBlockRow(
                            block = block,
                            isCurrent = isCurrent,
                            isPast = isPast,
                            blockStatus = blockStatus,
                            categoryColors = categoryColors,
                            onClick = { 
                                blockToEdit = block 
                                showBlockEditor = true
                            }
                        )
                    }
                }
            }
        }
        
        // Edit/Delete Dialog
        if (showBlockEditor) {
            RoutineBlockEditorSheet(
                categories = categories,
                initialBlock = blockToEdit,
                onDismiss = { showBlockEditor = false },
                onSave = { newBlock ->
                    if (blockToEdit == null) {
                        viewModel.addBlock(newBlock)
                    } else {
                        viewModel.updateBlock(newBlock)
                    }
                    showBlockEditor = false
                },
                onDelete = { blockId ->
                    viewModel.deleteBlock(blockId)
                    showBlockEditor = false
                }
            )
        }
    }
}

@Composable
private fun WeekStrip(selectedDate: LocalDate, onDateSelected: (LocalDate) -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    val today = LocalDate.now()
    val days = (0..6).map { today.plusDays(it.toLong()) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screen),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        days.forEach { date ->
            val isSelected = date == selectedDate
            val isToday = date == today
            val dayName = date.format(DateTimeFormatter.ofPattern("EEE")).take(1)
            val dayNum = date.dayOfMonth.toString()

            val bgColor by animateColorAsState(
                targetValue = when {
                    isSelected -> colors.primary
                    else -> Color.Transparent
                },
                animationSpec = tween(200),
                label = "weekDayBg"
            )

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.md))
                    .background(bgColor)
                    .then(
                        if (isToday && !isSelected)
                            Modifier.border(1.dp, colors.primary.copy(alpha = 0.5f), RoundedCornerShape(Radius.md))
                        else Modifier
                    )
                    .clickable { onDateSelected(date) }
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = dayName,
                    style = typo.caption.copy(
                        color = when {
                            isSelected -> colors.onPrimary
                            isToday   -> colors.primary
                            else      -> colors.textMuted
                        }
                    )
                )
                Text(
                    text = dayNum,
                    style = typo.bodyMedium.copy(
                        color = when {
                            isSelected -> colors.onPrimary
                            isToday   -> colors.primary
                            else      -> colors.textPrimary
                        },
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                    )
                )
                // Today dot indicator
                if (isToday) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(RoundedCornerShape(Radius.full))
                            .background(if (isSelected) colors.onPrimary else colors.primary)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleBlockRow(
    block: RoutineBlock,
    isCurrent: Boolean,
    isPast: Boolean,
    blockStatus: String? = null, // "done" | "skipped" | null
    categoryColors: Map<String, String> = emptyMap(),
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val isNeum = LocalIsNeumorphic.current
    val catColor = categoryColor(block.category, categoryColors)
    
    val opacity = if (isPast && !isCurrent) 0.5f else 1f
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screen)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top
    ) {
        // Time Column
        Column(
            modifier = Modifier.width(60.dp).padding(top = 16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = block.startTime,
                style = typo.monoNumbers.copy(
                    color = colors.textPrimary.copy(alpha = opacity),
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                )
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = block.endTime,
                style = typo.caption.copy(color = colors.textMuted.copy(alpha = opacity))
            )
        }
        
        // Timeline Node
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(32.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            // Vertical Line
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(colors.outline.copy(alpha = 0.5f))
            )
            // Node Dot
            Box(
                modifier = Modifier
                    .padding(top = 22.dp)
                    .size(if (isCurrent) 14.dp else 10.dp)
                    .clip(RoundedCornerShape(Radius.full))
                    .background(if (isCurrent) colors.primary else if (isPast) colors.outline else colors.textMuted)
                    .then(
                        if (isCurrent) Modifier.border(4.dp, colors.primary.copy(alpha = 0.3f), RoundedCornerShape(Radius.full))
                        else Modifier
                    )
            )
        }

        // Block Card
        AppCard(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = Spacing.md)
                .then(
                    if (isCurrent && !isNeum) Modifier.border(2.dp, colors.primary, RoundedCornerShape(Radius.lg))
                    else if (isCurrent && isNeum) Modifier.border(1.dp, colors.primary.copy(alpha = 0.5f), RoundedCornerShape(Radius.lg))
                    else Modifier
                )
                .clickable { onClick() },
            cornerRadius = Radius.lg
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md, vertical = Spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left border accent
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(32.dp)
                        .clip(RoundedCornerShape(Radius.full))
                        .background(catColor.copy(alpha = opacity))
                )
                
                Spacer(Modifier.width(Spacing.md))
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = block.label,
                        style = typo.bodyLarge.copy(
                            color = colors.textPrimary.copy(alpha = opacity),
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = block.category.uppercase(),
                        style = typo.caption.copy(
                            color = catColor.copy(alpha = opacity),
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    )
                }
                
                // Status icon — show if block is marked done or skipped
                if (blockStatus != null) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = if (blockStatus == "done") Icons.Outlined.CheckCircle else Icons.Outlined.Cancel,
                        contentDescription = blockStatus,
                        tint = if (blockStatus == "done") colors.success else colors.danger,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
