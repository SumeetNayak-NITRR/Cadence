package com.sumeet.cadence.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sumeet.cadence.data.model.ActivityLog

@Entity(tableName = "activity_log")
data class ActivityLogEntity(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    @ColumnInfo(name = "user_id") val userId: String? = null,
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
        userId      = userId,
        blockLabel  = blockLabel,
        category    = category,
        durationMin = durationMin,
        completedAt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date(completedAt)),
        linkedGoalId = linkedGoalId
    )
}

fun ActivityLog.toEntity() = ActivityLogEntity(
    userId      = userId,
    blockId     = blockId,
    blockLabel  = blockLabel ?: "",
    category    = category,
    status      = status,
    dateKey     = dateKey,
    durationMin = durationMin ?: 0,
    linkedGoalId = linkedGoalId,
    completedAt = try {
        completedAt?.let {
            java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
                .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                .parse(it.substringBefore("."))?.time // Handle fractional seconds safely
        } ?: System.currentTimeMillis()
    } catch (e: Exception) {
        System.currentTimeMillis()
    }
)
