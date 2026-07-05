package com.sumeet.cadence.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
                    isActive = isActive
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
fun TimetableBlockRow(block: RoutineBlock, isCompleted: Boolean, isActive: Boolean) {
    val baseColor = categoryColor(block.category)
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
                .clip(RoundedCornerShape(16.dp))
                .background(cardColor)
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
        }
    }
}
