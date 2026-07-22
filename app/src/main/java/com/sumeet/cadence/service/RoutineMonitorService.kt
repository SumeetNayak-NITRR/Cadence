package com.sumeet.cadence.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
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

    @Inject lateinit var routineRepository: RoutineRepository
    @Inject lateinit var goalRepository: com.sumeet.cadence.data.repository.GoalRepository
    @Inject lateinit var appPreferences: AppPreferences
    @Inject lateinit var distractionRepository: DistractionRepository
    @Inject lateinit var notificationManager: com.sumeet.cadence.util.JarvisNotificationManager
    @Inject lateinit var alarmScheduler: com.sumeet.cadence.util.AlarmScheduler

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    private lateinit var overlayManager: DistractionOverlayManager
    private lateinit var timerManager: FloatingTimerManager
    private lateinit var distractionMonitor: DistractionMonitor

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
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notif = notificationManager.buildForegroundNotification("Monitoring your routine…")
        startForeground(Constants.NOTIF_ID_MONITOR, notif)

        if (!PermissionHelper.allCriticalPermissionsGranted(this)) {
            Log.w("RoutineMonitorService", "Permissions missing. Please grant them in the app.")
        }

        if (!isMonitoringStarted) {
            isMonitoringStarted = true
            
            // Initial alarm schedule
            serviceScope.launch {
                val blocks = routineRepository.getTodaysBlocks()
                alarmScheduler.scheduleNextBlockAlarm(blocks)
            }

            startPomodoroLoop()
            distractionMonitor.start()
        }

        return START_STICKY
    }

    private fun startPomodoroLoop() {
        // React instantly to state changes for the widget UI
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
                    updateForegroundStatus()

                    if (FocusState.pomoTimeLeft.value == 0) {
                        FocusState.setFocusing(false)
                        notificationManager.sendPomodoroCompleteAlert(appPreferences.soundEnabled.value)
                        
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

                        updateForegroundStatus()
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
                    updateForegroundStatus()
                }
                delay(1000L)
            }
        }
    }

    private fun updateForegroundStatus() {
        val text = if (FocusState.isFocusing.value) {
            val mins = FocusState.pomoTimeLeft.value / 60
            val secs = FocusState.pomoTimeLeft.value % 60
            "Focusing: ${String.format("%02d:%02d", mins, secs)} remaining"
        } else {
            "Monitoring your routine…"
        }
        notificationManager.updateForegroundNotification(text)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        distractionMonitor.stop()
        serviceJob.cancel()
    }

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, RoutineMonitorService::class.java)
            context.startForegroundService(intent)
        }
    }
}
