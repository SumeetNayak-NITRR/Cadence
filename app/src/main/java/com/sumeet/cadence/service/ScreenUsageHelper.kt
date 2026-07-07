package com.sumeet.cadence.service

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import java.time.LocalDate
import java.time.ZoneId

object ScreenUsageHelper {

    /**
     * Parses every single UsageEvent today to calculate millisecond-accurate screen time per package.
     * Replicates the precision of the Zenith app algorithm.
     */
    fun fetchAppUsageToday(usageStatsManager: UsageStatsManager): Map<String, Long> {
        val currentTime = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        
        // Start of today
        val todayStart = LocalDate.now().atStartOfDay(zoneId).toInstant().toEpochMilli()
        
        // We will look back a little bit before midnight to catch sessions that carried over
        val startQuery = todayStart - (10 * 60 * 1000L) // 10 minutes before midnight
        
        val usageMap = mutableMapOf<String, Long>()
        
        var currentActivePkg: String? = null
        var currentActiveStartTime = 0L
        var isScreenOn = true // assume on initially until we see a screen event
        
        val events = try {
            usageStatsManager.queryEvents(startQuery, currentTime)
        } catch (e: Exception) {
            return emptyMap()
        }
        
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName
            val time = event.timeStamp
            
            // Only care about events that happen *after* we started tracking for today's context
            if (time < startQuery) continue
            
            when (event.eventType) {
                UsageEvents.Event.SCREEN_INTERACTIVE -> {
                    isScreenOn = true
                }
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                    isScreenOn = false
                    if (currentActivePkg != null) {
                        commitSegment(
                            usageMap,
                            currentActivePkg,
                            currentActiveStartTime,
                            time,
                            todayStart,
                            currentTime
                        )
                        currentActivePkg = null
                        currentActiveStartTime = 0L
                    }
                }
                UsageEvents.Event.ACTIVITY_RESUMED,
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    if (isScreenOn) {
                        // Ignore system UI popups
                        val className = event.className
                        if (className != null && (className.contains("Notification") || className.contains("Toast"))) {
                            continue
                        }
                        
                        if (currentActivePkg != null) {
                            commitSegment(
                                usageMap,
                                currentActivePkg,
                                currentActiveStartTime,
                                time,
                                todayStart,
                                currentTime
                            )
                        }
                        currentActivePkg = pkg
                        currentActiveStartTime = time
                    }
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    if (currentActivePkg == pkg) {
                        commitSegment(
                            usageMap,
                            currentActivePkg,
                            currentActiveStartTime,
                            time,
                            todayStart,
                            currentTime
                        )
                        currentActivePkg = null
                        currentActiveStartTime = 0L
                    }
                }
            }
        }
        
        // If an app is still open right now
        if (isScreenOn && currentActivePkg != null) {
            commitSegment(
                usageMap,
                currentActivePkg,
                currentActiveStartTime,
                currentTime,
                todayStart,
                currentTime
            )
        }
        
        return usageMap
    }

    private fun commitSegment(
        map: MutableMap<String, Long>,
        pkg: String?,
        startTime: Long,
        endTime: Long,
        todayStart: Long,
        endQuery: Long
    ) {
        if (pkg == null) return
        
        val segmentStart = maxOf(startTime, todayStart)
        val segmentEnd = minOf(endTime, endQuery)
        
        if (segmentStart < segmentEnd) {
            val duration = segmentEnd - segmentStart
            // Only count segments > 100ms
            if (duration > 100L) {
                map[pkg] = (map[pkg] ?: 0L) + duration
            }
        }
    }
}
