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
fun GoalsScreen(onBack: () -> Unit) {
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
                text = "Long-Term Goals",
                style = TextStyle(
                    fontFamily = InterFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            )
        }

        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            // Mock Goal Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ColSurface)
                    .padding(20.dp)
            ) {
                Text(
                    text = "Ship Cadence v1.0",
                    style = TextStyle(fontFamily = InterFamily, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Release the Android app to the Play Store.",
                    style = TextStyle(fontFamily = InterFamily, color = TextSecondary, fontSize = 14.sp)
                )
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = 0.8f,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = ColSuccess,
                    trackColor = ColBackground
                )
            }
        }
    }
}
