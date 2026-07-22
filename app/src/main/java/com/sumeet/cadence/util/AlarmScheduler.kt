package com.sumeet.cadence.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.sumeet.cadence.data.model.RoutineBlock
import com.sumeet.cadence.receiver.BlockAlarmReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleNextBlockAlarm(blocks: List<RoutineBlock>) {
        if (blocks.isEmpty()) return

        val now = LocalDateTime.now()
        val todayVal = now.dayOfWeek.value
        
        // Find blocks for today that haven't started yet
        val todaysBlocks = blocks.filter { it.days.contains(todayVal) }
        
        var nextBlock: RoutineBlock? = null
        var nextBlockStart: LocalDateTime? = null

        for (block in todaysBlocks) {
            val startTime = LocalTime.parse(block.startTime)
            val blockStartDateTime = LocalDateTime.of(now.toLocalDate(), startTime)
            
            if (blockStartDateTime.isAfter(now)) {
                if (nextBlockStart == null || blockStartDateTime.isBefore(nextBlockStart)) {
                    nextBlockStart = blockStartDateTime
                    nextBlock = block
                }
            }
        }

        if (nextBlock != null && nextBlockStart != null) {
            scheduleExactAlarm(nextBlock, nextBlockStart)
        }
    }

    private fun scheduleExactAlarm(block: RoutineBlock, time: LocalDateTime) {
        val intent = Intent(context, BlockAlarmReceiver::class.java).apply {
            action = BlockAlarmReceiver.ACTION_BLOCK_START
            putExtra("BLOCK_ID", block.id)
            putExtra("BLOCK_LABEL", block.label)
            putExtra("BLOCK_START", block.startTime)
            putExtra("BLOCK_END", block.endTime)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            block.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerTimeMs = time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTimeMs, pendingIntent)
                    Log.d("AlarmScheduler", "Scheduled exact alarm for ${block.label} at $time")
                } else {
                    Log.w("AlarmScheduler", "Cannot schedule exact alarms! Permission missing.")
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTimeMs, pendingIntent)
                Log.d("AlarmScheduler", "Scheduled exact alarm for ${block.label} at $time")
            }
        } catch (e: Exception) {
            Log.e("AlarmScheduler", "Failed to schedule exact alarm", e)
        }
    }
}
