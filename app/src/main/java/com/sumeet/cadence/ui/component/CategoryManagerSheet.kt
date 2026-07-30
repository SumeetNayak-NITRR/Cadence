package com.sumeet.cadence.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.sumeet.cadence.ui.theme.LocalAppColors
import com.sumeet.cadence.ui.theme.LocalAppTypography
import com.sumeet.cadence.ui.theme.Radius
import com.sumeet.cadence.ui.theme.Spacing

// Curated palette of 18 beautiful colors for categories
private val colorPalette = listOf(
    "#6C63FF", // Indigo
    "#A29BFE", // Lavender
    "#0984E3", // Blue
    "#74B9FF", // Sky blue
    "#00CEC9", // Teal
    "#55EFC4", // Mint
    "#1DD1A1", // Emerald
    "#6AB04C", // Green
    "#FDCB6E", // Amber
    "#FF9F43", // Orange
    "#FF7675", // Salmon
    "#FF6B6B", // Red
    "#FD79A8", // Pink
    "#E84393", // Hot pink
    "#B2BEC3", // Silver
    "#636E72", // Slate
    "#2D3436", // Charcoal
    "#FFFFFF"  // White
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagerSheet(
    categories: Set<String>,
    categoryColors: Map<String, String> = emptyMap(),
    onDismiss: () -> Unit,
    onAddCategory: (String) -> Unit,
    onRemoveCategory: (String) -> Unit,
    onSetCategoryColor: (String, String) -> Unit = { _, _ -> }
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var newCategoryText by remember { mutableStateOf("") }
    var showAddInput by remember { mutableStateOf(false) }
    // Which category is showing its color picker
    var expandedColorPicker by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceHigh,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .width(40.dp).height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.outline.copy(alpha = 0.4f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screen)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Manage Categories", style = typo.headingMedium.copy(color = colors.textPrimary))
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = colors.textSecondary)
                }
            }

            Text(
                text = "Add, remove, or assign unique colors to categories used across the app.",
                style = typo.bodyMedium.copy(color = colors.textSecondary)
            )

            // Add Category input
            AnimatedVisibility(
                visible = showAddInput,
                enter = expandVertically(tween(200)),
                exit = shrinkVertically(tween(200))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    OutlinedTextField(
                        value = newCategoryText,
                        onValueChange = { newCategoryText = it },
                        placeholder = { Text("New Category", style = typo.bodyMedium.copy(color = colors.textMuted)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outline.copy(alpha = 0.4f),
                            cursorColor = colors.primary
                        ),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(Radius.md),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (newCategoryText.isNotBlank()) {
                                onAddCategory(newCategoryText)
                                newCategoryText = ""
                                showAddInput = false
                            }
                        })
                    )
                    Button(
                        onClick = {
                            if (newCategoryText.isNotBlank()) {
                                onAddCategory(newCategoryText)
                                newCategoryText = ""
                                showAddInput = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                        shape = RoundedCornerShape(Radius.md),
                        modifier = Modifier.height(56.dp)
                    ) {
                        Text("Save")
                    }
                }
            }

            if (!showAddInput) {
                Button(
                    onClick = { showAddInput = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(Radius.md),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryPale,
                        contentColor = colors.primary
                    )
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Add Category", style = typo.labelLarge.copy(color = colors.primary, fontWeight = FontWeight.Bold))
                }
            }

            // List of Categories
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                items(categories.toList().sorted()) { category ->
                    val currentHex = categoryColors.entries
                        .firstOrNull { it.key.equals(category, ignoreCase = true) }?.value
                    val dotColor = currentHex?.let { parseHexColor(it) } ?: colors.textMuted
                    val isExpanded = expandedColorPicker == category

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.md))
                            .background(colors.surface)
                    ) {
                        // Category row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                // Color swatch — tap to open picker
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                        .border(
                                            1.5.dp,
                                            if (isExpanded) colors.primary else colors.outline.copy(alpha = 0.3f),
                                            CircleShape
                                        )
                                        .clickable {
                                            expandedColorPicker = if (isExpanded) null else category
                                        }
                                )
                                Text(
                                    category,
                                    style = typo.bodyLarge.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                            IconButton(onClick = { onRemoveCategory(category) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = colors.danger)
                            }
                        }

                        // Color picker panel (expandable)
                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically(tween(200)),
                            exit = shrinkVertically(tween(200))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.md)
                                    .padding(bottom = Spacing.md)
                            ) {
                                HorizontalDivider(
                                    color = colors.outline.copy(alpha = 0.3f),
                                    modifier = Modifier.padding(bottom = Spacing.sm)
                                )
                                Text(
                                    "Choose a color",
                                    style = typo.caption.copy(
                                        color = colors.textMuted,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Spacer(Modifier.height(Spacing.sm))
                                // 3-row grid of color swatches (6 per row)
                                colorPalette.chunked(6).forEach { rowColors ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    ) {
                                        rowColors.forEach { hex ->
                                            val c = parseHexColor(hex) ?: Color.Gray
                                            val isSelected = currentHex?.equals(hex, ignoreCase = true) == true
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(c)
                                                    .border(
                                                        width = if (isSelected) 2.5.dp else 0.dp,
                                                        color = if (isSelected) colors.textPrimary else Color.Transparent,
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        onSetCategoryColor(category, hex)
                                                        expandedColorPicker = null
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        Icons.Outlined.Check,
                                                        contentDescription = "Selected",
                                                        tint = if (hex == "#FFFFFF") Color.Black else Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
