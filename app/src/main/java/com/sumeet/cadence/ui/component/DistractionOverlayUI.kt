package com.sumeet.cadence.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumeet.cadence.ui.theme.ColPrimaryAccent
import com.sumeet.cadence.ui.theme.ColBackground
import com.sumeet.cadence.ui.theme.ColSurface
import com.sumeet.cadence.ui.theme.TextPrimary
import com.sumeet.cadence.ui.theme.TextSecondary
import com.sumeet.cadence.ui.component.cadenceSurface

@Composable
fun DistractionOverlayUI(
    blockLabel: String,
    appName: String,
    onCloseApp: () -> Unit,
    onSnooze: () -> Unit
) {
    // A full screen, slightly transparent overlay that completely blocks the app underneath
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE60D0D0D)), // 90% opacity of Background color
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(32.dp)
                .cadenceSurface(24.dp, 8.dp)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Hold on! ✋",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "You are supposed to be focusing on:",
                fontSize = 16.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = blockLabel,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = ColPrimaryAccent,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "Is $appName really necessary right now?",
                fontSize = 16.sp,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Button(
                onClick = onCloseApp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ColPrimaryAccent)
            ) {
                Text(
                    text = "Close $appName",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            TextButton(
                onClick = onSnooze,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "I need this for work (Snooze 5m)",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
            }
        }
    }
}
