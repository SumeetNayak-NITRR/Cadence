package com.sumeet.cadence.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material3.*
import androidx.compose.animation.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.content.Intent
import android.provider.Settings
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.sumeet.cadence.data.sync.SyncState
import com.sumeet.cadence.ui.component.AppCard
import com.sumeet.cadence.ui.component.EyebrowSection
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.viewmodel.SettingsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    navController: NavController,
    viewModel: SettingsViewModel = hiltViewModel(),
    statsViewModel: com.sumeet.cadence.ui.viewmodel.StatsViewModel = hiltViewModel()
) {
    val colors    = LocalAppColors.current
    val typo      = LocalAppTypography.current
    val isNeum    = LocalIsNeumorphic.current

    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val soundEnabled         by viewModel.soundEnabled.collectAsStateWithLifecycle()
    val pomoLength           by viewModel.pomoLength.collectAsStateWithLifecycle()
    val themeMode            by viewModel.themeMode.collectAsStateWithLifecycle()
    val syncState            by viewModel.syncState.collectAsStateWithLifecycle()
    val syncErrorMessage     by viewModel.syncErrorMessage.collectAsStateWithLifecycle()
    val lastSyncedAt         by viewModel.lastSyncedAt.collectAsStateWithLifecycle()
    val strictModeEnabled    by viewModel.strictModeEnabled.collectAsStateWithLifecycle()
    val hasUsageStats        by viewModel.hasUsageStatsPermission.collectAsStateWithLifecycle()
    val hasAccessibility     by viewModel.hasAccessibilityPermission.collectAsStateWithLifecycle()
    val hasOverlay           by viewModel.hasOverlayPermission.collectAsStateWithLifecycle()
    val hasNotification      by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()
    val hasExactAlarm        by viewModel.hasExactAlarmPermission.collectAsStateWithLifecycle()
    val categories           by viewModel.categories.collectAsStateWithLifecycle()
    val categoryColors       by viewModel.categoryColors.collectAsStateWithLifecycle()
    val statsUiState         by statsViewModel.uiState.collectAsStateWithLifecycle()
    val context              = LocalContext.current
    val lifecycleOwner       = LocalLifecycleOwner.current

    var showCategoryManager by remember { mutableStateOf(false) }
    var showAttendanceFolder by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.checkPermissions()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.checkPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
    ) {

        Spacer(Modifier.height(52.dp))

        // ── Avatar Section ────────────────────────────────────────────────────
        val userName = viewModel.userName ?: "Cadence User"
        val userEmail = viewModel.userEmail ?: "Your personal rhythm"
        val initials = userName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .map { it.first().uppercase() }
            .joinToString("")
            .ifBlank { "C" }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.primary.copy(alpha = if (colors.isDark) 0.08f else 0.06f),
                            Color.Transparent
                        )
                    )
                )
                .padding(vertical = Spacing.xl),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier            = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Avatar with gradient background
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    colors.primary,
                                    colors.primary.copy(alpha = 0.7f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text  = initials,
                        style = typo.headingLarge.copy(
                            color = colors.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(Modifier.height(Spacing.md))
                Text(userName, style = typo.headingMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.SemiBold))
                Spacer(Modifier.height(2.dp))
                Text(userEmail, style = typo.bodyMedium.copy(color = colors.textSecondary))
            }
        }

        Spacer(Modifier.height(Spacing.xl))

        // ── Appearance & Customization ────────────────────────────────────────
        EyebrowSection(label = "Appearance & Customization")
        AppCard(modifier = Modifier.padding(horizontal = Spacing.screen)) {
            ProfileToggleRow(
                label    = "Dark Mode",
                subtitle = "Switch between dark and light themes",
                checked  = themeMode == "dark",
                colors   = colors, typo = typo,
                onCheck  = { viewModel.setThemeMode(if (it) "dark" else "light") }
            )
            HorizontalDivider(color = colors.outline, thickness = 0.5.dp, modifier = Modifier.padding(vertical = Spacing.sm))
            ProfileActionRow(
                label = "Manage Categories", 
                icon = Icons.Outlined.Category, 
                colors = colors, 
                typo = typo
            ) {
                showCategoryManager = true
            }
        }

        Spacer(Modifier.height(Spacing.md))

        // ── Notifications ─────────────────────────────────────────────────────
        EyebrowSection(label = "Notifications")
        AppCard(modifier = Modifier.padding(horizontal = Spacing.screen)) {
            ProfileToggleRow(
                label    = "Push Notifications",
                subtitle = "Block transitions and daily summary",
                checked  = notificationsEnabled,
                colors   = colors, typo = typo,
                onCheck  = { viewModel.setNotificationsEnabled(it) }
            )
            Spacer(Modifier.height(Spacing.md))
            HorizontalDivider(color = colors.outline, thickness = 0.5.dp)
            Spacer(Modifier.height(Spacing.md))
            ProfileToggleRow(
                label    = "Sound Alerts",
                subtitle = "Pomodoro ticks and completion sounds",
                checked  = soundEnabled,
                colors   = colors, typo = typo,
                onCheck  = { viewModel.setSoundEnabled(it) }
            )
        }

        Spacer(Modifier.height(Spacing.md))

        // ── Focus (Pomodoro) ──────────────────────────────────────────────────
        EyebrowSection(label = "Focus")
        AppCard(modifier = Modifier.padding(horizontal = Spacing.screen)) {
            Text("Pomodoro Length", style = typo.bodyMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium))
            Text("${pomoLength.toInt()} minutes", style = typo.caption.copy(color = colors.textSecondary))
            Spacer(Modifier.height(Spacing.sm))
            Slider(
                value         = pomoLength,
                onValueChange = { viewModel.setPomoLength(it) },
                valueRange    = 15f..60f,
                steps         = 8,
                colors        = SliderDefaults.colors(
                    thumbColor       = colors.primary,
                    activeTrackColor = colors.primary
                )
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("15 min", style = typo.caption.copy(color = colors.textMuted))
                Text("60 min", style = typo.caption.copy(color = colors.textMuted))
            }
        }

        Spacer(Modifier.height(Spacing.md))

        // ── Permissions ────────────────────────────────────────────────────────
        EyebrowSection(label = "Permissions")
        AppCard(modifier = Modifier.padding(horizontal = Spacing.screen)) {
            PermissionStatusRow("Accessibility Service (Recommended)", "Instant distraction blocking & 0% battery drain", colors, typo, granted = hasAccessibility, onClick = {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            })
            HorizontalDivider(color = colors.outline, thickness = 0.5.dp, modifier = Modifier.padding(vertical = Spacing.sm))
            PermissionStatusRow("Usage Access (Fallback)", "Required if Accessibility is off", colors, typo, granted = hasUsageStats, onClick = {
                val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            })
            HorizontalDivider(color = colors.outline, thickness = 0.5.dp, modifier = Modifier.padding(vertical = Spacing.sm))
            PermissionStatusRow("Display Over Apps", "Required for focus overlay", colors, typo, granted = hasOverlay, onClick = {
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            })
            HorizontalDivider(color = colors.outline, thickness = 0.5.dp, modifier = Modifier.padding(vertical = Spacing.sm))
            PermissionStatusRow("Notifications", "Required for block alerts", colors, typo, granted = hasNotification, onClick = {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU && !hasNotification) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
            })
            
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                HorizontalDivider(color = colors.outline, thickness = 0.5.dp, modifier = Modifier.padding(vertical = Spacing.sm))
                PermissionStatusRow("Alarms & Reminders", "Required for exact schedule alerts", colors, typo, granted = hasExactAlarm, onClick = {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                })
            }
        }

        Spacer(Modifier.height(Spacing.md))

        // ── Cloud Sync ────────────────────────────────────────────────────────────────────
        EyebrowSection(label = "Cloud Sync")
        AppCard(
            modifier = Modifier
                .padding(horizontal = Spacing.screen)
                .clickable { if (syncState != SyncState.SYNCING) viewModel.triggerSync() }
        ) {
            // Status color bar
            val syncColor = when (syncState) {
                SyncState.SUCCESS -> colors.success
                SyncState.ERROR   -> colors.danger
                SyncState.SYNCING -> colors.primary
                SyncState.IDLE    -> colors.textMuted
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Left accent
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(40.dp)
                        .clip(RoundedCornerShape(Radius.full))
                        .background(syncColor)
                )
                Spacer(Modifier.width(Spacing.md))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = when (syncState) {
                            SyncState.SYNCING -> "Syncing…"
                            SyncState.SUCCESS -> "✅ Synced"
                            SyncState.ERROR   -> "⚠️ Sync failed — tap to retry"
                            SyncState.IDLE    -> "Tap to sync now"
                        },
                        style = typo.bodyMedium.copy(
                            color = when (syncState) {
                                SyncState.ERROR   -> colors.danger
                                SyncState.SUCCESS -> colors.success
                                else              -> colors.textPrimary
                            },
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Text(
                        text = lastSyncedAt?.let { ts ->
                            "Last synced: " + SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(ts))
                        } ?: "Never synced",
                        style = typo.caption.copy(color = colors.textMuted)
                    )
                    if (syncState == SyncState.ERROR && syncErrorMessage != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = syncErrorMessage!!,
                            style = typo.caption.copy(color = colors.danger)
                        )
                    }
                }
                if (syncState == SyncState.SYNCING) {
                    CircularProgressIndicator(
                        modifier    = Modifier.size(20.dp),
                        color       = colors.primary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(syncColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Sync,
                            contentDescription = "Sync",
                            tint     = syncColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.outline, thickness = 0.5.dp, modifier = Modifier.padding(vertical = Spacing.sm))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.signOut() }
                    .padding(vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Sign Out", tint = colors.warning, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Spacing.sm))
                Text("Sign Out", style = typo.bodyMedium.copy(color = colors.warning, fontWeight = FontWeight.Medium))
            }
        }

        Spacer(Modifier.height(Spacing.md))

        // ── About ─────────────────────────────────────────────────────────────
        EyebrowSection(label = "About")
        AppCard(modifier = Modifier.padding(horizontal = Spacing.screen)) {
            ProfileActionRow(label = "Schedule", icon = Icons.Outlined.CalendarMonth, colors = colors, typo = typo) {
                navController.navigate(Screen.Schedule.route)
            }
            HorizontalDivider(color = colors.outline, thickness = 0.5.dp, modifier = Modifier.padding(vertical = Spacing.sm))
            ProfileActionRow(label = "Goals", icon = Icons.Outlined.Flag, colors = colors, typo = typo) {
                navController.navigate(Screen.Goals.route)
            }
        }

        Spacer(Modifier.height(Spacing.xxl))
        
        // ── Class Attendance ────────────────────────────────────────────────────
        if (statsUiState.classAttendance.isNotEmpty()) {
            AppCard(modifier = Modifier.padding(horizontal = Spacing.screen)) {
                ProfileActionRow(
                    label = "Class Attendance", 
                    icon = Icons.Outlined.School, 
                    colors = colors, 
                    typo = typo
                ) {
                    showAttendanceFolder = !showAttendanceFolder
                }
                
                AnimatedVisibility(
                    visible = showAttendanceFolder,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    ) {
                        HorizontalDivider(color = colors.outline, thickness = 0.5.dp, modifier = Modifier.padding(bottom = Spacing.md))
                        statsUiState.classAttendance.forEachIndexed { index, stats ->
                            val isWarning = stats.percentage < 75f
                            val progressColor = if (isWarning) colors.danger else colors.primary

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stats.blockLabel,
                                        style = typo.labelLarge.copy(color = colors.textPrimary)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "${stats.totalAttended} / ${stats.totalScheduled} classes",
                                            style = typo.caption.copy(color = colors.textSecondary)
                                        )
                                        Text(
                                            text = "${stats.percentage.roundToInt()}%",
                                            style = typo.labelMedium.copy(color = if (isWarning) colors.danger else colors.textPrimary)
                                        )
                                    }

                                    Spacer(Modifier.height(8.dp))

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(Radius.full))
                                            .background(colors.background)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction = stats.percentage / 100f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(Radius.full))
                                                .background(progressColor)
                                        )
                                    }
                                }
                            }
                            
                            if (index < statsUiState.classAttendance.lastIndex) {
                                HorizontalDivider(
                                    color = colors.outline, 
                                    modifier = Modifier.padding(vertical = Spacing.md),
                                    thickness = 0.5.dp
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(Spacing.xxl))
        }

        // ── Version footer ────────────────────────────────────────────────────
        Text(
            text     = "Cadence v1.0.0",
            style    = typo.caption.copy(color = colors.textMuted),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = Spacing.xxl),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
    
    if (showCategoryManager) {
        com.sumeet.cadence.ui.component.CategoryManagerSheet(
            categories = categories,
            categoryColors = categoryColors,
            onDismiss = { showCategoryManager = false },
            onAddCategory = { viewModel.addCategory(it) },
            onRemoveCategory = { viewModel.removeCategory(it) },
            onSetCategoryColor = { cat, hex -> viewModel.setCategoryColor(cat, hex) }
        )
    }
}

@Composable
private fun ProfileToggleRow(
    label: String, subtitle: String, checked: Boolean,
    colors: AppColors, typo: AppTypography,
    onCheck: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label,    style = typo.bodyMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium))
            Text(subtitle, style = typo.caption.copy(color = colors.textSecondary))
        }
        Switch(
            checked         = checked,
            onCheckedChange = onCheck,
            colors          = SwitchDefaults.colors(
                checkedThumbColor  = colors.onPrimary,
                checkedTrackColor  = colors.primary,
            )
        )
    }
}

@Composable
private fun PermissionStatusRow(
    label: String, desc: String,
    colors: AppColors, typo: AppTypography,
    granted: Boolean = false,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = typo.bodyMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium))
            Text(desc,  style = typo.caption.copy(color = colors.textSecondary))
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(Radius.full))
                .background(if (granted) colors.success.copy(alpha = 0.12f) else colors.warning.copy(alpha = 0.12f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text  = if (granted) "Granted" else "Required",
                style = typo.caption.copy(
                    color      = if (granted) colors.success else colors.warning,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }
}

@Composable
private fun ProfileActionRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    colors: AppColors,
    typo: AppTypography,
    onClick: () -> Unit
) {
    Row(
        modifier          = Modifier.fillMaxWidth().clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(icon, contentDescription = label, tint = colors.primary, modifier = Modifier.size(18.dp))
            Text(label, style = typo.bodyMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium))
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
    }
}
