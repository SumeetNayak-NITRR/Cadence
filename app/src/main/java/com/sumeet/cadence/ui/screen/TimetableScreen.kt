package com.sumeet.cadence.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sumeet.cadence.data.model.RoutineBlock
import com.sumeet.cadence.ui.component.cadenceSurface
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.viewmodel.HomeViewModel
import com.sumeet.cadence.util.formatTime

@Composable
fun TimetableScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val allBlocks = uiState.allBlocks.sortedBy { it.startTime }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColBackground)
    ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 52.dp, bottom = 24.dp)
        ) {
            Text(
                text = "Today's Schedule",
                style = TextStyle(
                    fontFamily = InterFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${uiState.blocksDone} of ${uiState.blocksTotal} blocks completed",
                style = TextStyle(
                    fontFamily = InterFamily,
                    fontSize = 14.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)
        ) {
            items(allBlocks) { block ->
                val isCompleted = uiState.completedBlockIds.contains(block.id)
                val isActive = block.id == uiState.currentBlock?.id

                TimetableBlockRow(
                    block = block,
                    isCompleted = isCompleted,
                    isActive = isActive,
                    onEdit = { updatedBlock -> viewModel.updateBlock(updatedBlock) },
                    onDelete = { viewModel.deleteBlock(block.id) }
                )
                
                // Add a small connecting line between blocks (unless it's the last one)
                if (block != allBlocks.last()) {
                    Box(
                        modifier = Modifier
                            .padding(start = 28.dp)
                            .width(2.dp)
                            .height(24.dp)
                            .background(if (isCompleted) ColSuccess.copy(alpha = 0.5f) else ColSurface)
                    )
                }
            }
            item { Spacer(Modifier.height(100.dp)) }
        }
    }
}

@Composable
fun TimetableBlockRow(
    block: RoutineBlock, 
    isCompleted: Boolean, 
    isActive: Boolean,
    onEdit: (RoutineBlock) -> Unit,
    onDelete: () -> Unit
) {
    val baseColor = categoryColor(block.category, LocalCadenceColors.current.isDark)
    val cardColor = when {
        isActive -> baseColor.copy(alpha = 0.15f)
        isCompleted -> ColSurface.copy(alpha = 0.5f)
        else -> ColSurface
    }
    
    val textColor = when {
        isActive -> baseColor
        isCompleted -> TextSecondary
        else -> TextPrimary
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var editLabel by remember(block.label) { mutableStateOf(block.label) }
    var editStart by remember(block.startTime) { mutableStateOf(block.startTime) }
    var editEnd by remember(block.endTime) { mutableStateOf(block.endTime) }
    var editCategory by remember(block.category) { mutableStateOf(block.category) }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Routine Block", style = TextStyle(color = TextPrimary)) },
            text = { 
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BasicTextField(
                        value = editLabel,
                        onValueChange = { editLabel = it },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(ColBackground).padding(16.dp),
                        textStyle = TextStyle(fontFamily = InterFamily, fontSize = 15.sp, color = TextPrimary),
                        cursorBrush = SolidColor(ColPrimaryAccent)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BasicTextField(
                            value = editStart,
                            onValueChange = { editStart = it },
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(ColBackground).padding(16.dp),
                            textStyle = TextStyle(fontFamily = InterFamily, fontSize = 15.sp, color = TextPrimary),
                            cursorBrush = SolidColor(ColPrimaryAccent)
                        )
                        BasicTextField(
                            value = editEnd,
                            onValueChange = { editEnd = it },
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(ColBackground).padding(16.dp),
                            textStyle = TextStyle(fontFamily = InterFamily, fontSize = 15.sp, color = TextPrimary),
                            cursorBrush = SolidColor(ColPrimaryAccent)
                        )
                    }
                    BasicTextField(
                        value = editCategory,
                        onValueChange = { editCategory = it },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(ColBackground).padding(16.dp),
                        textStyle = TextStyle(fontFamily = InterFamily, fontSize = 15.sp, color = TextPrimary),
                        cursorBrush = SolidColor(ColPrimaryAccent)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { 
                    if (editLabel.isNotBlank()) {
                        onEdit(block.copy(
                            label = editLabel, 
                            startTime = editStart, 
                            endTime = editEnd, 
                            category = editCategory
                        ))
                    }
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
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Timeline node
        Box(
            modifier = Modifier
                .width(56.dp)
                .padding(end = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatTime(block.startTime),
                    style = TextStyle(
                        fontFamily = InterFamily,
                        fontSize = 12.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isActive) baseColor else TextSecondary
                    )
                )
            }
        }

        // Card
        Row(
            modifier = Modifier
                .weight(1f)
                .cadenceSurface(16.dp, 4.dp, cardColor)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isCompleted) ColSuccess else baseColor)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = block.label,
                    style = TextStyle(
                        fontFamily = InterFamily,
                        fontSize = 15.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = textColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (isCompleted) "Done" else "${formatTime(block.startTime)} - ${formatTime(block.endTime)}",
                    style = TextStyle(
                        fontFamily = InterFamily,
                        fontSize = 12.sp,
                        color = if (isCompleted) ColSuccess else TextSecondary,
                        fontWeight = if (isCompleted) FontWeight.Bold else FontWeight.Medium
                    )
                )
            }
            
            Spacer(Modifier.weight(1f))
            
            // Edit button
            TextButton(
                onClick = { showEditDialog = true },
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(32.dp)
            ) {
                Text("✏️", fontSize = 14.sp)
            }
        }
    }
}
