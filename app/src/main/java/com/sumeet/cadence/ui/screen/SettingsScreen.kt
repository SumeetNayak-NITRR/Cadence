package com.sumeet.cadence.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumeet.cadence.ui.theme.*

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    var notificationsEnabled by remember { mutableStateOf(true) }
    var soundEnabled by remember { mutableStateOf(false) }
    var pomoLength by remember { mutableStateOf(25f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColBackground)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 24.dp, top = 52.dp, bottom = 24.dp)
        ) {
            TextButton(onClick = onBack) {
                Text("← Back", color = ColPrimaryAccent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Settings",
                style = TextStyle(
                    fontFamily = InterFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            )
        }

        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            // Preferences Section
            SectionLabel("Preferences", Modifier.padding(bottom = 16.dp))
            
            SettingsRow(
                title = "Push Notifications",
                subtitle = "Reminders for upcoming blocks",
                content = {
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = { notificationsEnabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = ColBackground, checkedTrackColor = ColPrimaryAccent)
                    )
                }
            )
            Spacer(Modifier.height(12.dp))
            SettingsRow(
                title = "Pomodoro Sounds",
                subtitle = "Play a tick sound when focus timer is running",
                content = {
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = { soundEnabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = ColBackground, checkedTrackColor = ColPrimaryAccent)
                    )
                }
            )

            Spacer(Modifier.height(32.dp))

            // Timers Section
            SectionLabel("Pomodoro Timer", Modifier.padding(bottom = 16.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ColSurface)
                    .padding(20.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Focus Length", style = TextStyle(color = TextPrimary, fontWeight = FontWeight.Medium))
                    Text("${pomoLength.toInt()} min", style = TextStyle(color = ColPrimaryAccent, fontWeight = FontWeight.Bold))
                }
                Slider(
                    value = pomoLength,
                    onValueChange = { pomoLength = it },
                    valueRange = 15f..60f,
                    steps = 8,
                    colors = SliderDefaults.colors(thumbColor = ColPrimaryAccent, activeTrackColor = ColPrimaryAccent)
                )
            }
        }
    }
}

@Composable
fun SettingsRow(title: String, subtitle: String, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ColSurface)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = TextStyle(fontFamily = InterFamily, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp))
            Text(subtitle, style = TextStyle(fontFamily = InterFamily, color = TextSecondary, fontSize = 13.sp))
        }
        content()
    }
}
