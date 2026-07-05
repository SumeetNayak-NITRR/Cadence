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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.ui.component.cadenceSurface

@Composable
fun MorningBriefingScreen(onStartDay: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColBackground)
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Good Morning.",
            style = TextStyle(
                fontFamily = InterFamily,
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "You have 5 blocks and 3 tasks scheduled for today.",
            style = TextStyle(
                fontFamily = InterFamily,
                fontSize = 16.sp,
                color = TextSecondary
            ),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(Modifier.height(48.dp))

        // Weather Mock
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .cadenceSurface(16.dp, 4.dp)
                .padding(24.dp)
        ) {
            Text("☀️", fontSize = 32.sp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text("24°C, Clear", style = TextStyle(fontFamily = InterFamily, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp))
                Text("Perfect weather for a walk.", style = TextStyle(fontFamily = InterFamily, color = TextSecondary, fontSize = 14.sp))
            }
        }

        Spacer(Modifier.height(48.dp))

        // Motivational Quote
        Text(
            text = "\"The secret of getting ahead is getting started.\"",
            style = TextStyle(fontFamily = InterFamily, fontSize = 18.sp, color = ColPrimaryAccent, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text("- Mark Twain", style = TextStyle(color = TextSecondary, fontSize = 14.sp))

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onStartDay,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ColSuccess, contentColor = ColBackground)
        ) {
            Text("Start My Day", style = TextStyle(fontFamily = InterFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold))
        }
    }
}
