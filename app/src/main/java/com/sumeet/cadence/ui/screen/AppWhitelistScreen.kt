package com.sumeet.cadence.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.sumeet.cadence.data.model.AppInfo
import com.sumeet.cadence.data.model.AppStatus
import com.sumeet.cadence.ui.viewmodel.AppWhitelistViewModel
import com.sumeet.cadence.ui.theme.LocalAppColors
import com.sumeet.cadence.ui.theme.LocalAppTypography
import com.sumeet.cadence.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppWhitelistScreen(
    navController: NavController,
    viewModel: AppWhitelistViewModel = hiltViewModel()
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    val installedApps by viewModel.installedApps.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var searchQuery by remember { mutableStateOf("") }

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
                    .padding(top = 52.dp, start = Spacing.md, end = Spacing.screen, bottom = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                }
                Spacer(Modifier.width(Spacing.sm))
                Text(
                    text = "App Tracking",
                    style = typo.headingLarge.copy(color = colors.textPrimary)
                )
            }
            
            Text(
                text = "Select which apps should be blocked during focus, and which are always allowed.",
                style = typo.caption.copy(color = colors.textMuted),
                modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs)
            )

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screen, vertical = Spacing.sm),
                placeholder = { Text("Search installed apps...", color = colors.textMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = colors.textMuted) },
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.outline,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                )
            )

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.primary)
                }
            } else {
                val filteredApps = installedApps.filter { 
                    it.label.contains(searchQuery, ignoreCase = true) 
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 120.dp, start = Spacing.screen, end = Spacing.screen, top = Spacing.sm)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        AppItemRow(
                            app = app,
                            onStatusChange = { newStatus ->
                                viewModel.updateAppStatus(app.packageName, newStatus)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppItemRow(
    app: AppInfo,
    onStatusChange: (AppStatus) -> Unit
) {
    val colors = LocalAppColors.current
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .background(
                colors.surfaceHigh,
                RoundedCornerShape(16.dp)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // App Icon
        if (app.icon != null) {
            Image(
                painter = rememberDrawablePainter(app.icon),
                contentDescription = null,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.Gray.copy(alpha = 0.3f))
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // App Name
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = colors.textPrimary
            )
            val statusText = when (app.status) {
                AppStatus.BLOCKED -> "Blocked during focus"
                AppStatus.WHITELISTED -> "Always allowed"
                AppStatus.NEUTRAL -> "Unmonitored"
            }
            Text(
                text = statusText,
                fontSize = 11.sp,
                color = colors.textSecondary
            )
        }

        // Toggle Buttons
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            StatusIconButton(
                icon = Icons.Default.Remove,
                contentDescription = "Neutral",
                isSelected = app.status == AppStatus.NEUTRAL,
                selectedColor = Color(0xFF2196F3),
                unselectedColor = colors.textMuted.copy(alpha = 0.3f),
                onClick = { onStatusChange(AppStatus.NEUTRAL) }
            )
            StatusIconButton(
                icon = Icons.Default.CheckCircle,
                contentDescription = "Whitelisted",
                isSelected = app.status == AppStatus.WHITELISTED,
                selectedColor = Color(0xFF4CAF50),
                unselectedColor = colors.textMuted.copy(alpha = 0.3f),
                onClick = { onStatusChange(AppStatus.WHITELISTED) }
            )
            StatusIconButton(
                icon = Icons.Default.Block,
                contentDescription = "Blocked",
                isSelected = app.status == AppStatus.BLOCKED,
                selectedColor = Color(0xFFE53935),
                unselectedColor = colors.textMuted.copy(alpha = 0.3f),
                onClick = { onStatusChange(AppStatus.BLOCKED) }
            )
        }
    }
}

@Composable
fun StatusIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    selectedColor: Color,
    unselectedColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(if (isSelected) selectedColor.copy(alpha = 0.2f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isSelected) selectedColor else unselectedColor,
            modifier = Modifier.size(18.dp)
        )
    }
}
