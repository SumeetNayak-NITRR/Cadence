package com.sumeet.cadence.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sumeet.cadence.data.model.RoutineBlock
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Entity(tableName = "routine_blocks")
data class RoutineBlockEntity(
    @PrimaryKey val id: String,
    val label: String,
    @ColumnInfo(name = "start_time") val startTime: String,          // "09:00" (24h)
    @ColumnInfo(name = "end_time") val endTime: String,            // "11:00"
    val category: String,
    val template: String = "weekday",
    val days: String = "1,2,3,4,5", // comma-separated ints
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
    val color: String? = null,
    @ColumnInfo(name = "linked_goal_id") val linkedGoalId: String? = null,
    val location: String? = null,
    val description: String? = null,
    @ColumnInfo(name = "supabase_id") val supabaseId: String? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
) {
    fun toModel() = RoutineBlock(
        id        = id,
        label     = label,
        startTime = startTime,
        endTime   = endTime,
        category  = category,
        template  = template,
        days      = days.split(",").mapNotNull { it.trim().toIntOrNull() },
        sortOrder = sortOrder,
        color     = color,
        location  = location,
        description = description,
    )
}

fun RoutineBlock.toEntity() = RoutineBlockEntity(
    id        = id,
    label     = label,
    startTime = startTime,
    endTime   = endTime,
    category  = category,
    template  = template,
    days      = days.joinToString(","),
    sortOrder = sortOrder,
    color     = color,
    location  = location,
    description = description,
)
