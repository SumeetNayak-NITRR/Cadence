package com.sumeet.cadence.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AppUsageSession(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("package_name") val packageName: String = "",
    @SerialName("app_name") val appName: String = "",
    @SerialName("started_at") val startedAt: String = "",
    @SerialName("duration_min") val durationMin: Double = 0.0,
    @SerialName("date_key") val dateKey: String = ""
)
