package com.sumeet.cadence.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RoutineBlock(
    val id: String = java.util.UUID.randomUUID().toString(),
    @SerialName("user_id") val userId: String? = null,
    val label: String = "",
    @SerialName("start_time") val startTime: String = "",
    @SerialName("end_time") val endTime: String = "",
    val category: String = "",
    val template: String = "weekday",
    val days: List<Int> = listOf(1, 2, 3, 4, 5),
    @SerialName("sort_order") val sortOrder: Int = 0,
    val color: String? = null,
    val location: String? = null,
    val description: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)
