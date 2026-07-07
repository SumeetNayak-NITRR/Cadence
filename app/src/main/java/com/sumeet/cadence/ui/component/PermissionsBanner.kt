package com.sumeet.cadence.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sumeet.cadence.ui.theme.LocalAppColors
import com.sumeet.cadence.ui.theme.LocalAppTypography
import com.sumeet.cadence.ui.theme.Radius
import com.sumeet.cadence.ui.theme.Spacing

@Composable
fun PermissionsBanner(onGrantClicked: () -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.lg))
            .background(colors.primary.copy(alpha = 0.1f))
            .border(1.dp, colors.primary.copy(alpha = 0.5f), RoundedCornerShape(Radius.lg))
            .padding(Spacing.md)
    ) {
        Column {
            Text(
                text = "Missing Permissions",
                style = typo.headingMedium.copy(color = colors.primary)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "TrackerOS requires Usage Access and Display Over Other Apps permissions to block distractions.",
                style = typo.bodyMedium.copy(color = colors.textPrimary)
            )
            Spacer(Modifier.height(Spacing.md))
            Button(
                onClick = onGrantClicked,
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(Radius.md)
            ) {
                Text("Grant Permissions", style = typo.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
