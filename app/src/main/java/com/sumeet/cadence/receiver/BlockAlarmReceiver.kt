package com.sumeet.cadence.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BlockAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var notificationManager: com.sumeet.cadence.util.JarvisNotificationManager
    @Inject lateinit var routineRepository: com.sumeet.cadence.data.repository.RoutineRepository
    @Inject lateinit var alarmScheduler: com.sumeet.cadence.util.AlarmScheduler
    @Inject lateinit var appPreferences: com.sumeet.cadence.data.AppPreferences

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val scope = CoroutineScope(Dispatchers.IO)

        scope.launch {
            try {
                when (intent.action) {
                    Intent.ACTION_BOOT_COMPLETED -> {
                        // Reschedule alarms after reboot
                        val blocks = routineRepository.getTodaysBlocks()
                        alarmScheduler.scheduleNextBlockAlarm(blocks)
                        
                        // Restart foreground service
                        val serviceIntent = Intent(context, com.sumeet.cadence.service.RoutineMonitorService::class.java)
                        context.startForegroundService(serviceIntent)
                    }
                    ACTION_BLOCK_START -> {
                        val label = intent.getStringExtra("BLOCK_LABEL") ?: "Next Block"
                        val start = intent.getStringExtra("BLOCK_START") ?: ""
                        val end = intent.getStringExtra("BLOCK_END") ?: ""
                        
                        val isSoundEnabled = appPreferences.soundEnabled.value
                        
                        notificationManager.sendBlockAlert(
                            title = "Time for $label",
                            message = "$start - $end",
                            isSoundEnabled = isSoundEnabled
                        )

                        // Reset focus state
                        com.sumeet.cadence.data.FocusState.setFocusing(false)
                        val length = appPreferences.pomoLength.value.toInt() * 60
                        com.sumeet.cadence.data.FocusState.setTimeLeft(length)

                        // Schedule the next block
                        val blocks = routineRepository.getTodaysBlocks()
                        alarmScheduler.scheduleNextBlockAlarm(blocks)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_BLOCK_START = "com.sumeet.cadence.ACTION_BLOCK_START"
    }
}
