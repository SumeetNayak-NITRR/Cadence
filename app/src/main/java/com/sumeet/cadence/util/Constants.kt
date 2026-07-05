package com.sumeet.cadence.util

object Constants {
    const val CHANNEL_BLOCK_ALERTS = "block_alerts"
    const val CHANNEL_MONITOR      = "monitor"
    const val CHANNEL_DISTRACTION  = "distraction"

    const val NOTIF_ID_MONITOR     = 1001
    const val NOTIF_ID_BLOCK_START = 1002
    const val NOTIF_ID_DISTRACTION = 1003

    const val ACTION_BLOCK_START = "com.sumeet.cadence.BLOCK_START"
    const val ACTION_BLOCK_END   = "com.sumeet.cadence.BLOCK_END"

    val DEFAULT_BLOCKLIST = listOf(
        "com.instagram.android",
        "com.google.android.youtube",
        "com.snapchat.android",
        "com.twitter.android",
        "com.facebook.katana",
        "com.reddit.frontpage",
        "com.zhiliaoapp.musically",
        "com.netflix.mediaclient"
    )

    const val MONITOR_POLL_INTERVAL_MS = 30_000L
    const val SNOOZE_DURATION_MS       = 5 * 60 * 1000L
}
