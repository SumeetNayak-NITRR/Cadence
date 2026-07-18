package com.sumeet.cadence.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sumeet.cadence.data.model.Goal

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "user_id") val userId: String = "",
    val type: String = "",
    @ColumnInfo(name = "parent_id") val parentId: String? = null,
    val label: String,
    val icon: String? = null,
    @ColumnInfo(name = "value_type") val valueType: String? = null,
    @ColumnInfo(name = "current_value") val currentValue: Double? = 0.0,
    @ColumnInfo(name = "target_value") val targetValue: Double? = 100.0,
    val unit: String? = null,
    val direction: String? = null,
    val note: String? = null,
    val active: Boolean = true,
    @ColumnInfo(name = "auto_increment_on_done") val autoIncrementOnDone: Boolean = false,
    val category: String? = null,
    @ColumnInfo(name = "target_date") val targetDate: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: String = "",
    @ColumnInfo(name = "updated_at") val updatedAt: String = ""
) {
    fun toModel(): Goal = Goal(
        id = id,
        userId = userId,
        type = type,
        parentId = parentId,
        label = label,
        icon = icon,
        valueType = valueType,
        currentValue = currentValue,
        targetValue = targetValue,
        unit = unit,
        direction = direction,
        note = note,
        active = active,
        autoIncrementOnDone = autoIncrementOnDone,
        category = category,
        targetDate = targetDate,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun Goal.toEntity(): GoalEntity = GoalEntity(
    id = id,
    userId = userId,
    type = type,
    parentId = parentId,
    label = label,
    icon = icon,
    valueType = valueType,
    currentValue = currentValue,
    targetValue = targetValue,
    unit = unit,
    direction = direction,
    note = note,
    active = active,
    autoIncrementOnDone = autoIncrementOnDone,
    category = category,
    targetDate = targetDate,
    createdAt = createdAt,
    updatedAt = updatedAt
)
