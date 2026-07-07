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
import androidx.compose.material3.*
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.sumeet.cadence.ui.component.AppCard
import com.sumeet.cadence.ui.component.EyebrowSection
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.viewmodel.SettingsViewModel

@Composable
fun ProfileScreen(
    navController: NavController,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val colors    = LocalAppColors.current
    val typo      = LocalAppTypography.current
    val isNeum    = LocalIsNeumorphic.current

    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val soundEnabled         by viewModel.soundEnabled.collectAsStateWithLifecycle()
    val pomoLength           by viewModel.pomoLength.collectAsStateWithLifecycle()
    val themeMode            by viewModel.themeMode.collectAsStateWithLifecycle()
    val context              = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(52.dp))

        // ── Avatar Section ────────────────────────────────────────────────────
        Column(
            modifier            = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier         = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(colors.primaryPale),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text  = "C",
                    style = typo.headingLarge.copy(color = colors.primary, fontWeight = FontWeight.Bold)
                )
            }
            Spacer(Modifier.height(Spacing.sm))
            Text("Cadence", style = typo.headingMedium.copy(color = colors.textPrimary))
            Text("Your personal rhythm", style = typo.bodyMedium.copy(color = colors.textSecondary))
        }

        Spacer(Modifier.height(Spacing.xl))

        // ── Appearance ────────────────────────────────────────────────────────
        EyebrowSection(label = "Appearance")
        AppCard(modifier = Modifier.padding(horizontal = Spacing.screen)) {
            ProfileToggleRow(
                label    = "Dark Mode",
                subtitle = "Switch between dark and light themes",
                checked  = themeMode == "dark",
                colors   = colors, typo = typo,
                onCheck  = { viewModel.setThemeMode(if (it) "dark" else "light") }
            )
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
            Divider(color = colors.outline, thickness = 0.5.dp)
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

        EyebrowSection(label = "Distraction Blocker")
        AppCard(
            modifier = Modifier.padding(horizontal = Spacing.screen),
            onClick = { navController.navigate(Screen.AppWhitelist.route) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Allowed Apps", style = typo.bodyMedium.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium))
                    Text("Select which apps can bypass the blocker", style = typo.caption.copy(color = colors.textSecondary))
                }
                Icon(Icons.Outlined.ChevronRight, contentDescription = "Go", tint = colors.textMuted)
            }
        }

        Spacer(Modifier.height(Spacing.md))

        // ── Permissions ────────────────────────────────────────────────────────
        EyebrowSection(label = "Permissions")
        AppCard(modifier = Modifier.padding(horizontal = Spacing.screen)) {
            PermissionStatusRow("Accessibility Service", "Required for distraction detection", colors, typo, onClick = {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            })
            Divider(color = colors.outline, thickness = 0.5.dp, modifier = Modifier.padding(vertical = Spacing.sm))
            PermissionStatusRow("Display Over Apps", "Required for focus overlay", colors, typo, onClick = {
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            })
            Divider(color = colors.outline, thickness = 0.5.dp, modifier = Modifier.padding(vertical = Spacing.sm))
            PermissionStatusRow("Notifications", "Required for block alerts", colors, typo, granted = true, onClick = {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            })
        }

        Spacer(Modifier.height(Spacing.md))

        // ── About ─────────────────────────────────────────────────────────────
        EyebrowSection(label = "About")
        AppCard(modifier = Modifier.padding(horizontal = Spacing.screen)) {
            ProfileActionRow(label = "Schedule", icon = Icons.Outlined.CalendarMonth, colors = colors, typo = typo) {
                navController.navigate(Screen.Schedule.route)
            }
            Divider(color = colors.outline, thickness = 0.5.dp, modifier = Modifier.padding(vertical = Spacing.sm))
            ProfileActionRow(label = "Goals", icon = Icons.Outlined.Flag, colors = colors, typo = typo) {
                navController.navigate(Screen.Goals.route)
            }
        }

        Spacer(Modifier.height(Spacing.xxl))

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
