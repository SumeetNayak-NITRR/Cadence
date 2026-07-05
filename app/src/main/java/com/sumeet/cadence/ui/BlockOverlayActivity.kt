package com.sumeet.cadence.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumeet.cadence.ui.theme.ColBackground
import com.sumeet.cadence.ui.theme.ColWarning
import com.sumeet.cadence.ui.theme.InterFamily
import com.sumeet.cadence.ui.theme.TextPrimary

class BlockOverlayActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ColBackground)
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🛑",
                    fontSize = 72.sp
                )
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "Focus Mode Active",
                    style = TextStyle(
                        fontFamily = InterFamily,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColWarning
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "You are currently in a Pomodoro session. Put the phone down and get back to work.",
                    style = TextStyle(
                        fontFamily = InterFamily,
                        fontSize = 18.sp,
                        color = TextPrimary
                    ),
                    textAlign = TextAlign.Center
                )
                
                Spacer(Modifier.height(64.dp))
                
                Button(
                    onClick = { finish() },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ColWarning, contentColor = ColBackground)
                ) {
                    Text("Return to Focus", style = TextStyle(fontFamily = InterFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
    
    override fun onBackPressed() {
        // Prevent backing out into the blocked app
        finish()
    }
}
