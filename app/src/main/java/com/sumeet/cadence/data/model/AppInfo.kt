package com.sumeet.cadence.data.model

import android.graphics.drawable.Drawable

data class AppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable? = null,
    val status: AppStatus = AppStatus.NEUTRAL
)

enum class AppStatus {
    BLOCKED,
    WHITELISTED,
    NEUTRAL
}
