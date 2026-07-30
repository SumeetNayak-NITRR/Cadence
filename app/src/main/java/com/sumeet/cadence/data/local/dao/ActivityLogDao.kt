package com.sumeet.cadence.data.local.dao

import androidx.room.*
import com.sumeet.cadence.data.local.entity.ActivityLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityLogDao {

    @Query("SELECT * FROM activity_log WHERE date_key = :dateKey ORDER BY completed_at DESC")
    fun getLogsForDate(dateKey: String): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_log WHERE date_key = :dateKey ORDER BY completed_at DESC")
    suspend fun getLogsForDateOnce(dateKey: String): List<ActivityLogEntity>

    @Query("SELECT * FROM activity_log")
    suspend fun getAllActivityLogsOnce(): List<ActivityLogEntity>

    @Query("SELECT * FROM activity_log WHERE linked_goal_id = :goalId ORDER BY completed_at ASC")
    fun getLogsForGoal(goalId: String): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_log WHERE date_key >= :fromDate ORDER BY date_key DESC, completed_at DESC")
    suspend fun getLogsSince(fromDate: String): List<ActivityLogEntity>

    @Query("SELECT * FROM activity_log WHERE block_id = :blockId AND date_key = :dateKey LIMIT 1")
    suspend fun getLogForBlock(blockId: String, dateKey: String): ActivityLogEntity?

    @Upsert
    suspend fun upsert(log: ActivityLogEntity)

    @Query("DELETE FROM activity_log WHERE block_id = :blockId AND date_key = :dateKey")
    suspend fun deleteForBlock(blockId: String, dateKey: String)

    @Query("DELETE FROM activity_log WHERE length(block_id) != 36")
    suspend fun clearMockLogs()

    @Query("DELETE FROM activity_log WHERE block_id NOT IN (SELECT id FROM routine_blocks)")
    suspend fun clearOrphanLogs()

    @Query("DELETE FROM activity_log WHERE linked_goal_id IS NOT NULL AND linked_goal_id NOT IN (SELECT id FROM goals)")
    suspend fun clearOrphanLogsByGoal()
}
