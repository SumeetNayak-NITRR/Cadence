package com.sumeet.cadence.service

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.util.Log
import com.sumeet.cadence.data.AppPreferences
import com.sumeet.cadence.data.FocusState
import com.sumeet.cadence.data.model.DistractionEvent
import com.sumeet.cadence.data.repository.DistractionRepository
import com.sumeet.cadence.data.repository.RoutineRepository
import com.sumeet.cadence.util.todayDateKey
import kotlinx.coroutines.*
import java.time.LocalDateTime

/**
 * DistractionMonitor polls UsageStatsManager every 2 seconds to detect if
 * the user is using a distraction app during an active routine block or Pomodoro session.
 *
 * When detected, it shows a floating awareness overlay (SYSTEM_ALERT_WINDOW) — it does NOT
 * block the user. They can dismiss the overlay and keep using the app. This creates
 * friction and awareness without hard blocking.
 */
class DistractionMonitor(
    private val context: Context,
    private val appPreferences: AppPreferences,
    private val routineRepository: RoutineRepository,
    private val distractionRepository: DistractionRepository,
    private val overlayManager: DistractionOverlayManager,
    private val timerManager: FloatingTimerManager,
    private val scope: CoroutineScope
) {
    private val TAG = "DistractionMonitor"

    // UsageStatsManager for foreground app detection
    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    // Data class to track the time bank for a snoozed app
    data class SnoozeState(
        var remainingMillis: Long,
        var lastResumedAt: Long?
    )

    // Tracks which packages are currently snoozed (temporarily allowed)
    // Key: packageName, Value: current SnoozeState
    private val snoozedPackages = mutableMapOf<String, SnoozeState>()

    // Tracks the currently-shown overlay package to avoid re-triggering
    private var currentlyBlockedPackage: String? = null

    // Tracks the active distraction event ID for end-logging
    private var activeEventId: String? = null
    private var eventStartedAt: LocalDateTime? = null

    // Tracks packages that have exhausted their snooze timer for the current block
    private val exhaustedPackages = mutableSetOf<String>()

    // Track active context to reset snoozes/exhaustions when day changes
    private var lastDateKey: String? = null

    // State flow for the floating timer
    private val activeSnoozeEndFlow = kotlinx.coroutines.flow.MutableStateFlow<Long?>(null)

    private var monitorJob: Job? = null

    fun start() {
        monitorJob?.cancel()
        monitorJob = scope.launch {
            Log.d(TAG, "DistractionMonitor started")
            
            // Watch for Accessibility Service updates for instant reactions
            launch {
                CadenceAccessibilityService.foregroundPackageName.collect { pkg ->
                    if (pkg != null) {
                        try {
                            checkForegroundApp(pkg)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error checking foreground app via accessibility", e)
                        }
                    }
                }
            }

            // Fallback / heartbeat polling loop
            while (isActive) {
                try {
                    val pkg = if (!CadenceAccessibilityService.isServiceRunning) {
                        getForegroundApp()
                    } else {
                        CadenceAccessibilityService.foregroundPackageName.value
                    }
                    checkForegroundApp(pkg)
                } catch (e: Exception) {
                    Log.e(TAG, "Error checking foreground app", e)
                }
                // Poll every 2s if no accessibility, otherwise just check every 10s to keep snooze timers ticking
                delay(if (CadenceAccessibilityService.isServiceRunning) 10000L else 2000L)
            }
        }
    }

    fun stop() {
        monitorJob?.cancel()
        monitorJob = null
        withMain { 
            overlayManager.hideOverlay() 
            timerManager.hideTimer()
        }
        Log.d(TAG, "DistractionMonitor stopped")
    }

    private suspend fun checkForegroundApp(foregroundPackage: String?) {
        // Monitor when: Pomodoro is running OR any routine block is active
        val isPomodoro = FocusState.isFocusing.value
        val activeBlock = getActiveBlock()
        val hasActiveBlock = activeBlock != null

        // Check for day changes to reset state
        val dateKey = todayDateKey()
        if (dateKey != lastDateKey) {
            snoozedPackages.clear()
            exhaustedPackages.clear()
            lastDateKey = dateKey
        }

        if (!isPomodoro && !hasActiveBlock) {
            // Not in any focus context — hide overlay if showing
            if (currentlyBlockedPackage != null) {
                withMain { 
                    overlayManager.hideOverlay() 
                    timerManager.hideTimer()
                }
                currentlyBlockedPackage = null
            }
            return
        }

        // Pause logic: For any active snooze that is NOT the current foreground app, pause it.
        snoozedPackages.forEach { (pkg, state) ->
            if (pkg != foregroundPackage && state.lastResumedAt != null) {
                val spent = System.currentTimeMillis() - state.lastResumedAt!!
                state.remainingMillis -= spent
                state.lastResumedAt = null // Paused
            }
        }

        if (foregroundPackage == null) {
            // Do not hide the overlay or timer if UsageStats briefly returns null during transitions
            return
        }
        val blockLabel = when {
            activeBlock != null -> activeBlock.label
            isPomodoro -> "Pomodoro Focus"
            else -> "Focus"
        }

        // Check if this package is whitelisted (allowed)
        val whitelist = appPreferences.whitelistedApps.value
        if (whitelist.contains(foregroundPackage)) {
            withMain { timerManager.hideTimer() }
            if (currentlyBlockedPackage != null) {
                withMain { overlayManager.hideOverlay() }
                currentlyBlockedPackage = null
            }
            return
        }

        // Check if the package is in the user's blocked apps list
        val blockedApps = appPreferences.blockedApps.value
        if (!blockedApps.contains(foregroundPackage)) {
            // Not in blocked list — hide timer and overlay if showing
            withMain { 
                timerManager.hideTimer()
            }
            if (currentlyBlockedPackage != null) {
                withMain { 
                    overlayManager.hideOverlay() 
                }
                currentlyBlockedPackage = null
            }
            return
        }

        // Hard Block check: Has this app already exhausted its timer, or is Strict Mode on?
        val isStrict = appPreferences.strictModeEnabled.value
        if (isStrict || exhaustedPackages.contains(foregroundPackage)) {
            // If already showing overlay, skip
            if (currentlyBlockedPackage == foregroundPackage) return

            currentlyBlockedPackage = foregroundPackage
            val (appLabel, appIcon) = resolveAppInfo(foregroundPackage)
            
            withMain {
                timerManager.hideTimer()
                overlayManager.showHardBlockOverlay(
                    appName = appLabel,
                    appIcon = appIcon,
                    isStrict = isStrict,
                    onCloseApp = {
                        overlayManager.hideOverlay()
                        currentlyBlockedPackage = null
                        goToHomeScreen()
                    }
                )
            }
            return
        }

        // Check if this package is currently snoozed
        val state = snoozedPackages[foregroundPackage]
        if (state != null) {
            if (state.lastResumedAt == null) {
                // Resume the timer
                state.lastResumedAt = System.currentTimeMillis()
            }

            val elapsed = System.currentTimeMillis() - state.lastResumedAt!!
            val currentRemaining = state.remainingMillis - elapsed

            if (currentRemaining > 0) {
                // User is within their intentional snooze window — hide overlay, let them use it
                if (currentlyBlockedPackage != null) {
                    withMain { overlayManager.hideOverlay() }
                    currentlyBlockedPackage = null
                }
                // Show the floating timer pill with the new absolute end time
                activeSnoozeEndFlow.value = System.currentTimeMillis() + currentRemaining
                withMain { timerManager.showTimer(activeSnoozeEndFlow) }
                return
            } else {
                // Snooze expired — kick user out of the app and HARD BLOCK
                snoozedPackages.remove(foregroundPackage)
                exhaustedPackages.add(foregroundPackage)
                activeSnoozeEndFlow.value = null
                
                if (currentlyBlockedPackage != null) {
                    withMain { overlayManager.hideOverlay() }
                    currentlyBlockedPackage = null
                }
                withMain { timerManager.hideTimer() }
                goToHomeScreen()
                return
            }
        } else {
            // No snooze active for this app, hide timer if showing
            withMain { timerManager.hideTimer() }
        }

        // If we already show the overlay for this exact package, do nothing
        if (currentlyBlockedPackage == foregroundPackage) return

        // New distraction detected — show the overlay
        Log.d(TAG, "Distraction detected: $foregroundPackage during '$blockLabel'")
        currentlyBlockedPackage = foregroundPackage

        val (appLabel, appIcon) = resolveAppInfo(foregroundPackage)

        // Log distraction event start
        val now = LocalDateTime.now()
        eventStartedAt = now
        val event = DistractionEvent(
            dateKey = todayDateKey(),
            packageName = foregroundPackage,
            appName = appLabel,
            blockLabel = blockLabel,
            startedAt = now.toString(),
            overlayShown = true
        )
        scope.launch(Dispatchers.IO) {
            activeEventId = distractionRepository.recordDistractionStart(event)
        }

        withMain {
            timerManager.hideTimer()
            overlayManager.showOverlay(
                activeBlockLabel = blockLabel,
                appName = appLabel,
                appIcon = appIcon,
                onDismiss = {
                    // User chose to close the app
                    overlayManager.hideOverlay()
                    currentlyBlockedPackage = null
                    goToHomeScreen()
                    // Log dismissal
                    logEventEnd(dismissed = true)
                },
                onSnooze = { durationMinutes ->
                    overlayManager.hideOverlay()
                    currentlyBlockedPackage = null
                    val durationMillis = durationMinutes * 60 * 1000L
                    snoozedPackages[foregroundPackage] = SnoozeState(
                        remainingMillis = durationMillis,
                        lastResumedAt = System.currentTimeMillis() // start immediately
                    )
                    // Log intentional snooze
                    logEventEnd(snoozed = true, durationMin = durationMinutes.toDouble())
                }
            )
        }
    }

    private fun logEventEnd(
        dismissed: Boolean = false,
        snoozed: Boolean = false,
        durationMin: Double? = null
    ) {
        val id = activeEventId ?: return
        val startedAt = eventStartedAt ?: return
        val endedAt = LocalDateTime.now()
        val actualDuration = durationMin
            ?: (java.time.Duration.between(startedAt, endedAt).toMinutes().toDouble())

        scope.launch(Dispatchers.IO) {
            distractionRepository.recordDistractionEnd(
                eventId = id,
                endedAt = endedAt.toString(),
                durationMin = actualDuration,
                dismissed = dismissed,
                snoozed = snoozed
            )
            activeEventId = null
            eventStartedAt = null
        }
    }

    private var lastEventTime: Long = 0L
    private var currentForegroundPackage: String? = null

    private fun getForegroundApp(): String? {
        val end = System.currentTimeMillis()

        // First run initialization
        if (lastEventTime == 0L) {
            val begin = end - 1000 * 60 // last 1 minute
            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY, begin, end
            )
            currentForegroundPackage = stats?.maxByOrNull { it.lastTimeUsed }?.packageName
            lastEventTime = end
            return currentForegroundPackage
        }

        // Real-time tracking using exact UsageEvents
        val events = usageStatsManager.queryEvents(lastEventTime, end)
        val event = android.app.usage.UsageEvents.Event()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED) {
                currentForegroundPackage = event.packageName
            } else if (event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_PAUSED ||
                       event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_STOPPED) {
                if (currentForegroundPackage == event.packageName) {
                    currentForegroundPackage = null
                }
            }
        }

        lastEventTime = end
        return currentForegroundPackage
    }

    private suspend fun getActiveBlock() = withContext(Dispatchers.IO) {
        try {
            val blocks = routineRepository.getTodaysBlocks()
            val now = java.time.LocalTime.now()
            val nowStr = String.format("%02d:%02d", now.hour, now.minute)
            blocks.find { block ->
                val startTime = block.startTime.substring(0, 5)
                val endTime = block.endTime.substring(0, 5)
                nowStr >= startTime && nowStr < endTime
            }
        } catch (e: Exception) { null }
    }

    private fun resolveAppInfo(packageName: String): Pair<String, Drawable?> {
        return try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
            val label = pm.getApplicationLabel(appInfo).toString()
            val icon = pm.getApplicationIcon(appInfo)
            label to icon
        } catch (e: Exception) {
            packageName to null
        }
    }

    private fun withMain(block: () -> Unit) {
        scope.launch(Dispatchers.Main) { block() }
    }

    private fun goToHomeScreen() {
        val intent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
            addCategory(android.content.Intent.CATEGORY_HOME)
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }
}
