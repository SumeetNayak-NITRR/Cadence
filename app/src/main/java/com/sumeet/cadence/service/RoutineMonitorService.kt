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
import com.sumeet.cadence.data.model.ActivityLog
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import com.sumeet.cadence.data.AppPreferences
import com.sumeet.cadence.data.FocusState
import com.sumeet.cadence.data.repository.DistractionRepository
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

    @Inject
    lateinit var goalRepository: com.sumeet.cadence.data.repository.GoalRepository

    @Inject
    lateinit var appPreferences: AppPreferences

    @Inject
    lateinit var distractionRepository: DistractionRepository

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    private lateinit var overlayManager: DistractionOverlayManager
    private lateinit var timerManager: FloatingTimerManager
    private lateinit var distractionMonitor: DistractionMonitor

    private var lastActiveBlockId: String? = null
    private var isMonitoringStarted = false

    override fun onCreate() {
        super.onCreate()
        overlayManager = DistractionOverlayManager(this)
        timerManager = FloatingTimerManager(this, appPreferences)
        distractionMonitor = DistractionMonitor(
            context = this,
            appPreferences = appPreferences,
            routineRepository = routineRepository,
            distractionRepository = distractionRepository,
            overlayManager = overlayManager,
            timerManager = timerManager,
            scope = serviceScope
        )
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(Constants.NOTIF_ID_MONITOR, buildNotification())

        if (!PermissionHelper.allCriticalPermissionsGranted(this)) {
            Log.w("RoutineMonitorService", "Permissions missing. Please grant them in the app.")
        }

        if (!isMonitoringStarted) {
            isMonitoringStarted = true
            startMonitoringLoop()
            startPomodoroLoop()
            distractionMonitor.start()
        }

        return START_STICKY
    }

    private fun startMonitoringLoop() {
        serviceScope.launch {
            while (isActive) {
                try {
                    if (PermissionHelper.allCriticalPermissionsGranted(this@RoutineMonitorService)) {
                        checkRoutineTransitions()
                    }
                } catch (e: Exception) {
                    Log.e("RoutineMonitorService", "Error in monitoring loop", e)
                }
                delay(5000L) // Check routine transitions every 5 seconds
            }
        }
    }

    private fun startPomodoroLoop() {
        // React instantly to state changes for the widget UI (no 1s polling delay)
        serviceScope.launch {
            kotlinx.coroutines.flow.combine(
                FocusState.isFocusing, 
                FocusState.isFullscreenOpen
            ) { running, isFullscreen ->
                running && !isFullscreen
            }.collect { shouldShow ->
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    try {
                        if (shouldShow) timerManager.showPomodoroWidget() 
                        else timerManager.hidePomodoroWidget()
                    } catch (_: Exception) {}
                }
            }
        }

        // 1-second interval loop for timer tick and notifications
        serviceScope.launch {
            while (isActive) {
                val running = FocusState.isFocusing.value
                val timeLeft = FocusState.pomoTimeLeft.value

                if (running && timeLeft > 0) {
                    FocusState.tick()
                    updateForegroundNotification()

                    if (FocusState.pomoTimeLeft.value == 0) {
                        FocusState.setFocusing(false)
                        sendPushNotification(
                            "Focus Session Complete",
                            "Take a break! You've earned it."
                        )
                        
                        // Log activity if linked to a Goal
                        val goalId = FocusState.linkedGoalId.value
                        if (goalId != null) {
                            serviceScope.launch {
                                val log = ActivityLog(
                                    blockId = UUID.randomUUID().toString(),
                                    dateKey = LocalDate.now().toString(),
                                    status = "done",
                                    category = "Focus",
                                    durationMin = 25,
                                    completedAt = LocalDateTime.now().toString(),
                                    linkedGoalId = goalId
                                )
                                routineRepository.logActivity(log)
                                goalRepository.incrementGoalProgress(goalId, 25.0 / 60.0)
                            }
                            FocusState.setLinkedGoalId(null)
                        }

                        if (appPreferences.soundEnabled.value) {
                            try {
                                val uri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                                android.media.RingtoneManager.getRingtone(applicationContext, uri)?.play()
                            } catch (e: Exception) { }
                        }
                        updateForegroundNotification()
                    } else if (FocusState.pomoTimeLeft.value % 60 == 0) {
                        if (appPreferences.soundEnabled.value) {
                            try {
                                val tg = android.media.ToneGenerator(android.media.AudioManager.STREAM_NOTIFICATION, 30)
                                tg.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 100)
                                tg.release()
                            } catch (e: Exception) { }
                        }
                    }
                } else if (!running && timeLeft != 25 * 60) {
                    updateForegroundNotification()
                }
                delay(1000L)
            }
        }
    }


    private suspend fun checkRoutineTransitions() {
        val blocks = routineRepository.getTodaysBlocks()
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
                FocusState.setFocusing(false)
                FocusState.setTimeLeft(appPreferences.pomoLength.value.toInt() * 60)
            }
            lastActiveBlockId = activeBlock?.id
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        distractionMonitor.stop()
        serviceJob.cancel()
    }

    private fun buildNotification(): Notification {
        val text = if (FocusState.isFocusing.value) {
            val mins = FocusState.pomoTimeLeft.value / 60
            val secs = FocusState.pomoTimeLeft.value % 60
            "Focusing: ${String.format("%02d:%02d", mins, secs)} remaining"
        } else {
            "Monitoring your routine…"
        }

        return NotificationCompat.Builder(this, Constants.CHANNEL_MONITOR)
            .setContentTitle("Cadence")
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
        ).apply { description = "Keeps Cadence running in the background" }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, RoutineMonitorService::class.java)
            context.startForegroundService(intent)
        }
    }
}
