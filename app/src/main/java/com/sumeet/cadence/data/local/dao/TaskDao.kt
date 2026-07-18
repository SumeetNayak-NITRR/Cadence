package com.sumeet.cadence.data.local.dao

import androidx.room.*
import com.sumeet.cadence.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    /** Today's tasks — reactive Flow so UI updates automatically */
    @Query("SELECT * FROM tasks WHERE date_key = :dateKey OR carried_over = 1")
    fun getTasksForDate(dateKey: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE linked_goal_id = :goalId ORDER BY created_at ASC")
    fun getTasksForGoal(goalId: String): Flow<List<TaskEntity>>

    /** Today's tasks — one-shot suspend (for ViewModel init) */
    @Query("SELECT * FROM tasks WHERE date_key = :dateKey ORDER BY done ASC, created_at ASC")
    suspend fun getTasksForDateOnce(dateKey: String): List<TaskEntity>

    /**
     * Rollover: incomplete tasks from ALL previous days.
     * These bubble up into today's list automatically.
     */
    @Query("SELECT * FROM tasks WHERE done = 0 AND date_key < :dateKey ORDER BY date_key DESC, created_at ASC")
    suspend fun getIncompleteTasksBefore(dateKey: String): List<TaskEntity>

    @Upsert
    suspend fun upsert(task: TaskEntity)

    @Upsert
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Query("UPDATE tasks SET done = :done, completed_at = :completedAt, updated_at = :now WHERE id = :id")
    suspend fun setDone(id: String, done: Boolean, completedAt: String?, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET text = :text, updated_at = :now WHERE id = :id")
    suspend fun updateText(id: String, text: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)
}
