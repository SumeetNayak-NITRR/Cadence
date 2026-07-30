package com.sumeet.cadence.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sumeet.cadence.data.model.Task

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val text: String,
    val done: Boolean = false,
    @ColumnInfo(name = "date_key") val dateKey: String,            // "2026-07-06" LOCAL date — never UTC
    @ColumnInfo(name = "carried_over") val carriedOver: Boolean = false,
    @ColumnInfo(name = "completed_at") val completedAt: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: String? = null,
    @ColumnInfo(name = "linked_goal_id") val linkedGoalId: String? = null,
    @ColumnInfo(name = "linked_block_id") val linkedBlockId: String? = null,
    val priority: Int = 0,
    @ColumnInfo(name = "due_date") val dueDate: String? = null,
    val status: String = "todo",
    @ColumnInfo(name = "supabase_id") val supabaseId: String? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
) {
    fun toModel() = Task(
        id          = id,
        text        = text,
        done        = done,
        dateKey     = dateKey,
        carriedOver = carriedOver,
        completedAt = completedAt,
        createdAt   = createdAt,
        linkedGoalId = linkedGoalId,
        linkedBlockId = linkedBlockId,
        priority    = priority,
        dueDate     = dueDate,
        status      = status
    )
}

fun Task.toEntity(targetDateKey: String? = null) = TaskEntity(
    id          = id,
    text        = text,
    done        = done,
    dateKey     = targetDateKey ?: dateKey,
    carriedOver = carriedOver,
    completedAt = completedAt,
    createdAt   = createdAt,
    linkedGoalId = linkedGoalId,
    linkedBlockId = linkedBlockId,
    priority    = priority,
    dueDate     = dueDate,
    status      = status
)
