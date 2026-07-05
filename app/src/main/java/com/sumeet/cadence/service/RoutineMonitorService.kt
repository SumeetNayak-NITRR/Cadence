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

@AndroidEntryPoint
class RoutineMonitorService : Service() {

    @Inject
    lateinit var routineRepository: RoutineRepository

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)
    
    private lateinit var appUsageTracker: AppUsageTracker
    private lateinit var distractionDetector: DistractionDetector
    private lateinit var overlayManager: DistractionOverlayManager
    
    private var snoozeUntil: Long = 0L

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

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, Constants.CHANNEL_MONITOR)
            .setContentTitle("TrackerOS")
            .setContentText("Monitoring your routine…")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setSilent(true)
            .build()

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
