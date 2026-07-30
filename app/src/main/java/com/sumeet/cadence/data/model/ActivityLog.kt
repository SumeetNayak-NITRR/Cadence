package com.sumeet.cadence.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ActivityLog(
    @SerialName("block_id") val blockId: String,
    @SerialName("date_key") val dateKey: String,
    @SerialName("status") val status: String,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("block_label") val blockLabel: String? = null,
    @SerialName("category") val category: String? = null,
    @SerialName("duration_min") val durationMin: Int? = null,
    @SerialName("completed_at") val completedAt: String? = null,
    @SerialName("linked_goal_id") val linkedGoalId: String? = null
)
