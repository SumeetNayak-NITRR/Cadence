package com.sumeet.cadence.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Task(
    val id: String = java.util.UUID.randomUUID().toString(),
    @SerialName("user_id") val userId: String? = null,
    val text: String = "",
    val done: Boolean = false,
    @SerialName("date_key") val dateKey: String = "",
    @SerialName("carried_over") val carriedOver: Boolean = false,
    @SerialName("completed_at") val completedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("linked_goal_id") val linkedGoalId: String? = null,
    @SerialName("linked_block_id") val linkedBlockId: String? = null,
    val priority: Int = 0, // 0: Low, 1: Medium, 2: High
    @SerialName("due_date") val dueDate: String? = null,
    val status: String = "todo" // "todo", "in_progress", "done"
)
