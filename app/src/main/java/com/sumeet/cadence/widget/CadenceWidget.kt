package com.sumeet.cadence.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.sumeet.cadence.MainActivity
import com.sumeet.cadence.data.local.CadenceDatabase
import com.sumeet.cadence.data.local.entity.RoutineBlockEntity
import com.sumeet.cadence.util.todayDateKey
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class CadenceWidget : GlanceAppWidget() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun database(): CadenceDatabase
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // Fetch data
        val entryPoint = EntryPointAccessors.fromApplication(context, WidgetEntryPoint::class.java)
        val db = entryPoint.database()
        
        val today = LocalDate.now().dayOfWeek.value
        val allBlocks = db.routineBlockDao().getAllBlocksOnce().filter { today.toString() in it.days }
        val dateKey = todayDateKey()
        val logs = db.activityLogDao().getLogsForDateOnce(dateKey)
        val completedBlockIds = logs.map { it.blockId }.toSet()

        val nowTime = LocalTime.now()
        var currentBlock: RoutineBlockEntity? = null
        val futureBlocks = mutableListOf<RoutineBlockEntity>()

        for (block in allBlocks) {
            val start = parseTime(block.startTime)
            val end = parseTime(block.endTime)
            
            if (completedBlockIds.contains(block.id)) continue
            
            if (nowTime.isAfter(start) && nowTime.isBefore(end)) {
                currentBlock = block
            } else if (nowTime.isBefore(start) || currentBlock != null) {
                // If it's in the future, or we already found the current block so this must be next
                futureBlocks.add(block)
            }
        }

        // We only want the next block
        val nextBlock = futureBlocks.firstOrNull()

        provideContent {
            GlanceTheme {
                WidgetContent(currentBlock, nextBlock)
            }
        }
    }

    private fun parseTime(timeStr: String): LocalTime {
        return try {
            LocalTime.parse(timeStr.take(5), DateTimeFormatter.ofPattern("HH:mm"))
        } catch (e: Exception) {
            LocalTime.MIN
        }
    }
}

@Composable
fun WidgetContent(currentBlock: RoutineBlockEntity?, nextBlock: RoutineBlockEntity?) {
    val context = LocalContext.current
    val openAppIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface) // Dynamic colors
            .cornerRadius(16.dp)
            .padding(16.dp)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        if (currentBlock == null && nextBlock == null) {
            // Done for the day
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🎉",
                    style = TextStyle(fontSize = 32.sp)
                )
                Spacer(GlanceModifier.height(8.dp))
                Text(
                    text = "All done for today!",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        } else {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                if (currentBlock != null) {
                    Text(
                        text = "NOW",
                        style = TextStyle(
                            color = GlanceTheme.colors.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = currentBlock.label,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurface,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = "${currentBlock.startTime} — ${currentBlock.endTime}",
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            )
                        }
                        
                        // Checkmark button to mark done
                        val markDoneParams = actionParametersOf(WidgetActionReceiver.BlockIdKey to currentBlock.id)
                        Box(
                            modifier = GlanceModifier
                                .size(40.dp)
                                .background(GlanceTheme.colors.primary)
                                .cornerRadius(20.dp)
                                .clickable(actionRunCallback<WidgetActionReceiver>(markDoneParams)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✓", style = TextStyle(color = GlanceTheme.colors.onPrimary, fontSize = 20.sp))
                        }
                    }
                }
                
                if (currentBlock != null && nextBlock != null) {
                    Spacer(GlanceModifier.height(12.dp))
                    Box(modifier = GlanceModifier.fillMaxWidth().height(1.dp).background(GlanceTheme.colors.outline)) {}
                    Spacer(GlanceModifier.height(12.dp))
                }
                
                if (nextBlock != null) {
                    Text(
                        text = "NEXT",
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = nextBlock.label,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = nextBlock.startTime,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    )
                }
            }
        }
    }
}
