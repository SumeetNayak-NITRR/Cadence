package com.sumeet.cadence.service

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build

class AppUsageTracker(private val context: Context) {

    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    /**
     * Retrieves the package name of the app currently in the foreground.
     * Requires PACKAGE_USAGE_STATS permission to return accurate results.
     */
    fun getForegroundApp(): String? {
        var foregroundApp: String? = null
        val time = System.currentTimeMillis()
        
        // Query events from the last 10 seconds to catch recent app switches
        val usageEvents = usageStatsManager.queryEvents(time - 1000 * 10, time)
        val event = UsageEvents.Event()

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            // If an app was moved to the foreground (or resumed)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && event.eventType == UsageEvents.Event.ACTIVITY_RESUMED)
            ) {
                foregroundApp = event.packageName
            }
            // If the app was paused/stopped, don't set it to null immediately
            // because a new event might just follow. The loop will end with the LAST event.
        }

        return foregroundApp
    }
}
