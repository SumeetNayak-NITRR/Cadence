package com.sumeet.cadence.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Goal(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val type: String = "",
    @SerialName("parent_id") val parentId: String? = null,
    val label: String = "",
    val icon: String? = null,
    @SerialName("value_type") val valueType: String? = null,
    @SerialName("current_value") val currentValue: Double? = null,
    @SerialName("target_value") val targetValue: Double? = null,
    val unit: String? = null,
    val direction: String? = null,
    val note: String? = null,
    val active: Boolean = true,
    @SerialName("auto_increment_on_done") val autoIncrementOnDone: Boolean = false,
    val category: String? = null,
    @SerialName("target_date") val targetDate: String? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)
