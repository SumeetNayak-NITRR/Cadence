package com.sumeet.cadence.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DistractionEvent(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("block_id") val blockId: String? = null,
    @SerialName("block_label") val blockLabel: String = "",
    @SerialName("block_category") val blockCategory: String = "",
    @SerialName("package_name") val packageName: String = "",
    @SerialName("app_name") val appName: String = "",
    @SerialName("started_at") val startedAt: String = "",
    @SerialName("ended_at") val endedAt: String? = null,
    @SerialName("duration_min") val durationMin: Double? = null,
    @SerialName("overlay_shown") val overlayShown: Boolean = false,
    val dismissed: Boolean = false,
    val snoozed: Boolean = false,
    val ignored: Boolean = false,
    @SerialName("date_key") val dateKey: String = ""
)
