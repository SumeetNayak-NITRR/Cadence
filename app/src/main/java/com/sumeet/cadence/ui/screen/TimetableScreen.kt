package com.sumeet.cadence.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
                
                Row {
                    // Import schedule button
                    IconButton(onClick = { viewModel.injectUserTimetable() }, modifier = Modifier
                        .clip(RoundedCornerShape(Radius.full))
                        .background(colors.surface)) {
                        Icon(Icons.Default.Add, contentDescription = "Import Schedule", tint = colors.textPrimary) // Re-using add icon or change to something else
                        Text("📥", fontSize = 16.sp) // Emoji override
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    // Add block button
                    IconButton(onClick = { 
                        blockToEdit = null
                        showBlockEditor = true 
                    }, modifier = Modifier
                        .clip(RoundedCornerShape(Radius.full))
                        .background(colors.surface)) {
                        Icon(Icons.Default.Add, contentDescription = "Add Block", tint = colors.textPrimary)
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
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 120.dp)
            ) {
                if (filteredBlocks.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillParentMaxWidth().padding(top = 80.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🌴", fontSize = 48.sp)
                            Spacer(Modifier.height(Spacing.lg))
                            Text(
                                "Free day ahead.",
                                style = typo.headingMedium.copy(color = colors.textPrimary)
                            )
                            Spacer(Modifier.height(Spacing.xs))
                            Text(
                                "Enjoy your rest or jump into spontaneous goals.",
                                style = typo.bodyMedium.copy(color = colors.textSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                                modifier = Modifier.padding(horizontal = Spacing.lg)
                            )
                        }
                    }
                } else {
                    items(filteredBlocks) { block ->
                        // Only show current/past visual state if the selected day is today
                        val isToday = selectedDate == today
                        val isCurrent = isToday && block.id == uiState.currentBlock?.id
                        val isPast = isToday && uiState.completedBlockIds.contains(block.id)
                        
                        ScheduleBlockRow(
                            block = block,
                            isCurrent = isCurrent,
                            isPast = isPast,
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
            val dayName = date.format(DateTimeFormatter.ofPattern("EEE")).take(1)
            val dayNum = date.dayOfMonth.toString()
            
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.full))
                    .background(if (isSelected) colors.primary else Color.Transparent)
                    .clickable { onDateSelected(date) }
                    .padding(horizontal = 12.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = dayName,
                    style = typo.caption.copy(color = if (isSelected) colors.onPrimary else colors.textMuted)
                )
                Text(
                    text = dayNum,
                    style = typo.bodyMedium.copy(
                        color = if (isSelected) colors.onPrimary else colors.textPrimary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                )
            }
        }
    }
}

@Composable
private fun ScheduleBlockRow(block: RoutineBlock, isCurrent: Boolean, isPast: Boolean, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val isNeum = LocalIsNeumorphic.current
    val catColor = categoryColor(block.category)
    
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
                    .padding(top = 22.dp) // align with text visually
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
            }
        }
    }
}
