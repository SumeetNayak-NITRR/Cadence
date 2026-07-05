package com.sumeet.cadence.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.sumeet.cadence.R
import com.sumeet.cadence.data.repository.RoutineRepository
import com.sumeet.cadence.util.Constants
import com.sumeet.cadence.util.PermissionHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import javax.inject.Inject
import com.sumeet.cadence.data.AppPreferences
import com.sumeet.cadence.data.FocusState
import com.sumeet.cadence.data.model.RoutineBlock

@AndroidEntryPoint
class RoutineMonitorService : Service() {

    @Inject
    lateinit var routineRepository: RoutineRepository
    
    @Inject
    lateinit var appPreferences: AppPreferences

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)
    
    private lateinit var appUsageTracker: AppUsageTracker
    private lateinit var distractionDetector: DistractionDetector
    private lateinit var overlayManager: DistractionOverlayManager
    
    private var snoozeUntil: Long = 0L
    private var lastActiveBlockId: String? = null

    override fun onCreate() {
        super.onCreate()
        appUsageTracker = AppUsageTracker(this)
        distractionDetector = DistractionDetector()
        overlayManager = DistractionOverlayManager(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(Constants.NOTIF_ID_MONITOR, buildNotification())
        
        if (!PermissionHelper.allCriticalPermissionsGranted(this)) {
            Log.w("RoutineMonitorService", "Permissions missing. Please grant them in the app.")
            // We can still run the foreground service to not crash, but monitoring will fail.
        }
        
        // Start polling loop
        startMonitoringLoop()
        startPomodoroLoop()
        
        return START_STICKY
    }
    
    private fun startMonitoringLoop() {
        // Cancel any existing loop if startCommand is called multiple times
        serviceJob.cancelChildren()
        
        serviceScope.launch {
            while (isActive) {
                try {
                    val isSnoozed = System.currentTimeMillis() < snoozeUntil
                    if (!isSnoozed && PermissionHelper.allCriticalPermissionsGranted(this@RoutineMonitorService)) {
                        checkCurrentState()
                    }
                } catch (e: Exception) {
                    Log.e("RoutineMonitorService", "Error in monitoring loop", e)
                }
                delay(2000L) // Poll every 2 seconds
            }
        }
    }
    
    private fun startPomodoroLoop() {
        serviceScope.launch {
            while (isActive) {
                if (FocusState.isFocusing.value && FocusState.pomoTimeLeft.value > 0) {
                    FocusState.tick()
                    
                    // Update foreground notification with countdown
                    updateForegroundNotification()
                    
                    if (FocusState.pomoTimeLeft.value == 0) {
                        FocusState.setFocusing(false)
                        sendPushNotification(
                            "Focus Session Complete", 
                            "Take a break! You've earned it."
                        )
                        // Reset notification text back to normal
                        updateForegroundNotification()
                    }
                } else if (!FocusState.isFocusing.value && FocusState.pomoTimeLeft.value != 25 * 60) {
                    // Update foreground notification when paused or reset
                    updateForegroundNotification()
                }
                delay(1000L)
            }
        }
    }
    
    private suspend fun checkCurrentState() {
        // 1. Get current routine blocks
        val blocks = routineRepository.getTodaysBlocks()
        
        // Find the active block
        val now = java.time.LocalTime.now()
        val nowStr = String.format("%02d:%02d", now.hour, now.minute)
        
        val activeBlock = blocks.find { block -> 
            val startTime = block.startTime.substring(0, 5)
            val endTime = block.endTime.substring(0, 5)
            nowStr >= startTime && nowStr < endTime
        }
        
        // Notify on block transition
        if (activeBlock?.id != lastActiveBlockId) {
            if (activeBlock != null && lastActiveBlockId != null) {
                sendPushNotification(
                    "Time for ${activeBlock.label}",
                    "${activeBlock.startTime} - ${activeBlock.endTime}"
                )
                // If Pomodoro is running and block changes, it stops (HomeViewModel handles this already, or we do it here)
                FocusState.setFocusing(false)
                FocusState.setTimeLeft(appPreferences.pomoLength.value.toInt() * 60)
            }
            lastActiveBlockId = activeBlock?.id
        }
        
        // 2. Get foreground app
        val foregroundApp = appUsageTracker.getForegroundApp()
        
        // 3. Detect Distraction
        if (distractionDetector.isDistraction(foregroundApp, activeBlock)) {
            withContext(Dispatchers.Main) {
                overlayManager.showOverlay(
                    activeBlockLabel = activeBlock?.label ?: "Work",
                    appName = foregroundApp ?: "App",
                    onSnooze = {
                        // Snooze for 5 minutes
                        snoozeUntil = System.currentTimeMillis() + (5 * 60 * 1000)
                    }
                )
            }
        } else {
            // Hide overlay if the user switched away from the distraction manually or no distraction
            withContext(Dispatchers.Main) {
                overlayManager.hideOverlay()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        overlayManager.hideOverlay()
    }

    private fun buildNotification(): Notification {
        val title = "TrackerOS"
        val text = if (FocusState.isFocusing.value) {
            val mins = FocusState.pomoTimeLeft.value / 60
            val secs = FocusState.pomoTimeLeft.value % 60
            "Focusing: ${String.format("%02d:%02d", mins, secs)} remaining"
        } else {
            "Monitoring your routine…"
        }
        
        return NotificationCompat.Builder(this, Constants.CHANNEL_MONITOR)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }
            
    private fun updateForegroundNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(Constants.NOTIF_ID_MONITOR, buildNotification())
    }
    
    private fun sendPushNotification(title: String, text: String) {
        if (!appPreferences.notificationsEnabled.value) return
        
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(this, Constants.CHANNEL_MONITOR)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
            
        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            Constants.CHANNEL_MONITOR,
            "Routine Monitor",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Keeps TrackerOS running in the background" }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, RoutineMonitorService::class.java)
            context.startForegroundService(intent)
        }
    }
}
