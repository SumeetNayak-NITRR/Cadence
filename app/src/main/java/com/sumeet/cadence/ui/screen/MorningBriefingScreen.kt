package com.sumeet.cadence.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.component.AppCard

@Composable
fun MorningBriefingScreen(onStartDay: () -> Unit) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(Spacing.xxxl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Good Morning.",
            style = typo.displayLarge.copy(color = colors.textPrimary)
        )
        Spacer(Modifier.height(Spacing.lg))
        Text(
            text = "You have 5 blocks and 3 tasks scheduled for today.",
            style = typo.bodyMedium.copy(color = colors.textSecondary),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(Modifier.height(Spacing.xxxl))

        // Weather Mock
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("☀️", style = typo.displayLarge)
                Spacer(Modifier.width(Spacing.lg))
                Column {
                    Text("24°C, Clear", style = typo.bodyLarge.copy(color = colors.textPrimary, fontWeight = FontWeight.Bold))
                    Text("Perfect weather for a walk.", style = typo.bodyMedium.copy(color = colors.textSecondary))
                }
            }
        }

        Spacer(Modifier.height(Spacing.xxxl))

        // Motivational Quote
        Text(
            text = "\"The secret of getting ahead is getting started.\"",
            style = typo.bodyLarge.copy(color = colors.primary, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(Spacing.sm))
        Text("- Mark Twain", style = typo.caption.copy(color = colors.textSecondary))

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onStartDay,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(Radius.lg),
            colors = ButtonDefaults.buttonColors(containerColor = colors.success, contentColor = colors.background)
        ) {
            Text("Start My Day", style = typo.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
    }
}
