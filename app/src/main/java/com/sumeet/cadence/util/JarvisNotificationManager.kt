package com.sumeet.cadence.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import com.sumeet.cadence.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JarvisNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createChannels()
    }

    private fun createChannels() {
        // Foreground Service Channel
        val monitorChannel = NotificationChannel(
            Constants.CHANNEL_MONITOR,
            "Routine Monitor",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Keeps Cadence running in the background" }
        
        // High Priority Alerts (Block Starts, Distractions)
        val alertsChannel = NotificationChannel(
            "CADENCE_ALERTS",
            "Jarvis Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply { 
            description = "High priority notifications for schedule changes"
            enableVibration(true)
        }

        notificationManager.createNotificationChannels(listOf(monitorChannel, alertsChannel))
    }

    fun buildForegroundNotification(text: String): Notification {
        return NotificationCompat.Builder(context, Constants.CHANNEL_MONITOR)
            .setContentTitle("Cadence")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    fun updateForegroundNotification(text: String) {
        notificationManager.notify(Constants.NOTIF_ID_MONITOR, buildForegroundNotification(text))
    }

    fun sendBlockAlert(title: String, message: String, isSoundEnabled: Boolean) {
        val builder = NotificationCompat.Builder(context, "CADENCE_ALERTS")
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        if (isSoundEnabled) {
            val uri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
            builder.setSound(uri)
        }

        notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
    }

    fun sendPomodoroCompleteAlert(isSoundEnabled: Boolean) {
        sendBlockAlert("Focus Session Complete", "Take a break! You've earned it.", isSoundEnabled)
    }
}
