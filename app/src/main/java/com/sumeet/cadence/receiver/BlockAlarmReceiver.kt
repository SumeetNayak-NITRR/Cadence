package com.sumeet.cadence.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Stub receiver for AlarmManager block alerts and BOOT_COMPLETED.
 * Phase 3 will implement: restarting RoutineMonitorService + rescheduling alarms.
 */
class BlockAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                // TODO Phase 3: restart RoutineMonitorService + reschedule alarms
            }
            else -> {
                // TODO Phase 3: handle block start alarm → post notification
            }
        }
    }
}
