package com.sumeet.cadence.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.sumeet.cadence.ui.component.AppCard
import com.sumeet.cadence.ui.theme.LocalAppColors
import com.sumeet.cadence.ui.theme.LocalAppTypography
import com.sumeet.cadence.ui.theme.Radius
import com.sumeet.cadence.ui.theme.Spacing
import com.sumeet.cadence.ui.viewmodel.AppWhitelistViewModel
import com.sumeet.cadence.ui.viewmodel.InstalledApp

@Composable
fun AppWhitelistScreen(
    navController: NavController,
    viewModel: AppWhitelistViewModel = hiltViewModel()
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val whitelistedApps by viewModel.whitelistedApps.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    var showSystemApps by remember { mutableStateOf(false) }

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
                    .padding(top = 52.dp, start = Spacing.md, end = Spacing.screen, bottom = Spacing.lg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                }
                Spacer(Modifier.width(Spacing.sm))
                Text(
                    text = "Allowed Apps",
                    style = typo.headingLarge.copy(color = colors.textPrimary)
                )
            }
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screen),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Show System Apps",
                    style = typo.bodyMedium.copy(color = colors.textSecondary)
                )
                Switch(
                    checked = showSystemApps,
                    onCheckedChange = { showSystemApps = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onPrimary,
                        checkedTrackColor = colors.primary
                    )
                )
            }
            
            Spacer(Modifier.height(Spacing.md))
            Text(
                text = "Turn ON to ALLOW an app during Focus blocks.",
                style = typo.caption.copy(color = colors.textMuted),
                modifier = Modifier.padding(horizontal = Spacing.screen)
            )
            Spacer(Modifier.height(Spacing.md))

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.primary)
                }
            } else {
                val filteredApps = installedApps.filter { if (!showSystemApps) !it.isSystemApp else true }
                
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 120.dp, start = Spacing.screen, end = Spacing.screen)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        AppWhitelistRow(
                            app = app,
                            isWhitelisted = whitelistedApps.contains(app.packageName),
                            onToggle = { viewModel.toggleAppWhitelist(app.packageName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppWhitelistRow(
    app: InstalledApp,
    isWhitelisted: Boolean,
    onToggle: () -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xs),
        cornerRadius = Radius.md
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = typo.bodyLarge.copy(color = colors.textPrimary, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    style = typo.caption.copy(color = colors.textMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            Switch(
                checked = isWhitelisted,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onPrimary,
                    checkedTrackColor = colors.primary
                )
            )
        }
    }
}
