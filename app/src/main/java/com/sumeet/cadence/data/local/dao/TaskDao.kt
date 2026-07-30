package com.sumeet.cadence.data.local.dao

import androidx.room.*
import com.sumeet.cadence.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    /** Active tasks — reactive Flow so UI updates automatically. 
        Returns all incomplete tasks, plus tasks completed exactly on this date */
    @Query("SELECT * FROM tasks WHERE done = 0 OR completed_at = :dateKey OR (done = 1 AND completed_at IS NULL AND date_key = :dateKey)")
    fun getTasksForDate(dateKey: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    fun getAllTasksFlow(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE linked_goal_id = :goalId ORDER BY created_at ASC")
    fun getTasksForGoal(goalId: String): Flow<List<TaskEntity>>

    /** Today's tasks — one-shot suspend (for ViewModel init) */
    @Query("SELECT * FROM tasks WHERE done = 0 OR completed_at = :dateKey OR (done = 1 AND completed_at IS NULL AND date_key = :dateKey) ORDER BY done ASC, created_at ASC")
    suspend fun getTasksForDateOnce(dateKey: String): List<TaskEntity>



    @Upsert
    suspend fun upsert(task: TaskEntity)

    @Upsert
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Query("UPDATE tasks SET done = :done, completed_at = :completedAt, updated_at = :now WHERE id = :id")
    suspend fun setDone(id: String, done: Boolean, completedAt: String?, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET status = :status, done = :done, updated_at = :now WHERE id = :id")
    suspend fun setStatus(id: String, status: String, done: Boolean, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET text = :text, updated_at = :now WHERE id = :id")
    suspend fun updateText(id: String, text: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM tasks WHERE length(id) != 36 OR text LIKE 'Mock Task%'")
    suspend fun clearMockTasks()

    @Query("DELETE FROM tasks WHERE linked_block_id IS NOT NULL AND linked_block_id NOT IN (SELECT id FROM routine_blocks)")
    suspend fun clearOrphanTasksByBlock()

    @Query("DELETE FROM tasks WHERE linked_goal_id IS NOT NULL AND linked_goal_id NOT IN (SELECT id FROM goals)")
    suspend fun clearOrphanTasksByGoal()
}
