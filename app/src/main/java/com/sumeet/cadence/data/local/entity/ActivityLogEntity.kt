package com.sumeet.cadence.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sumeet.cadence.data.model.ActivityLog

@Entity(tableName = "activity_log")
data class ActivityLogEntity(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    @ColumnInfo(name = "block_id") val blockId: String,
    @ColumnInfo(name = "block_label") val blockLabel: String = "",
    val category: String? = null,
    val status: String,             // "done" | "skipped"
    @ColumnInfo(name = "date_key") val dateKey: String,
    @ColumnInfo(name = "duration_min") val durationMin: Int = 0,
    @ColumnInfo(name = "journal_emoji") val journalEmoji: String? = null,
    @ColumnInfo(name = "journal_note") val journalNote: String? = null,
    @ColumnInfo(name = "completed_at") val completedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "linked_goal_id") val linkedGoalId: String? = null,
    @ColumnInfo(name = "supabase_id") val supabaseId: String? = null
) {
    fun toModel() = ActivityLog(
        blockId     = blockId,
        dateKey     = dateKey,
        status      = status,
        category    = category,
        durationMin = durationMin,
        completedAt = completedAt.toString(),
        linkedGoalId = linkedGoalId
    )
}

fun ActivityLog.toEntity() = ActivityLogEntity(
    blockId     = blockId,
    category    = category,
    status      = status,
    dateKey     = dateKey,
    durationMin = durationMin ?: 0,
    linkedGoalId = linkedGoalId
)
