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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumeet.cadence.ui.theme.ColPrimaryAccent
import com.sumeet.cadence.ui.theme.InterFamily
import com.sumeet.cadence.ui.theme.TextPrimary

@Composable
fun PermissionsBanner(onGrantClicked: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ColPrimaryAccent.copy(alpha = 0.1f))
            .border(1.dp, ColPrimaryAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Column {
            Text(
                text = "Missing Permissions",
                style = TextStyle(fontFamily = InterFamily, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ColPrimaryAccent)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "TrackerOS requires Usage Access and Display Over Other Apps permissions to block distractions.",
                style = TextStyle(fontFamily = InterFamily, fontSize = 13.sp, color = TextPrimary)
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onGrantClicked,
                colors = ButtonDefaults.buttonColors(containerColor = ColPrimaryAccent),
                modifier = Modifier.fillMaxWidth().height(40.dp)
            ) {
                Text("Grant Permissions", style = TextStyle(fontFamily = InterFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}
